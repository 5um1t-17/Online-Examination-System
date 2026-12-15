package com.example.exam.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

@WebListener
public class DatabaseMigrator implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        try (Connection connection = Database.getConnection()) {
            boolean postgres = Database.isPostgres(connection);
            com.example.exam.session.SessionStore.initialize(connection);
            boolean examsTableExisted = tableExists(connection, "exams");
            if (postgres) initializePostgresSchema(connection);
            migrate(connection, postgres, examsTableExisted);
            event.getServletContext().log("Exam and retake database migration completed.");
            AdminBootstrap.initialize(event.getServletContext());
        } catch (SQLException e) {
            throw new IllegalStateException("Could not prepare the exam tables. Check the database configuration.", e);
        }
    }

    private void initializePostgresSchema(Connection connection) throws SQLException {
        boolean originalAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (InputStream input = DatabaseMigrator.class.getResourceAsStream("/sql/schema-postgresql.sql")) {
            if (input == null) throw new SQLException("PostgreSQL schema resource is missing.");
            try (Statement statement = connection.createStatement()) {
                // Serialize first-time setup across instances and apply RLS atomically.
                statement.execute("SELECT pg_advisory_xact_lock(739214608125)");
                try (ResultSet result = statement.executeQuery("SELECT COUNT(*), BOOL_AND(c.relrowsecurity) "
                        + "FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace "
                        + "WHERE n.nspname=current_schema() AND c.relkind='r' AND c.relname IN "
                        + "('students','admins','questions','exams','exam_questions','exam_results','result_answers')")) {
                    result.next();
                    if (result.getInt(1) == 7 && result.getBoolean(2)) {
                        connection.commit();
                        return;
                    }
                }
            }
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?m)^\\s*--.*$", "");
            try (Statement statement = connection.createStatement()) {
                for (String command : sql.split(";")) {
                    if (!command.isBlank()) statement.executeUpdate(command);
                }
            }
            connection.commit();
        } catch (IOException e) {
            connection.rollback();
            throw new SQLException("Could not read the PostgreSQL schema resource.", e);
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(originalAutoCommit);
        }
    }

    private void migrate(Connection connection, boolean postgres, boolean examsTableExisted) throws SQLException {
        if (!postgres) try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS exams ("
                    + "id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "title VARCHAR(160) NOT NULL,"
                    + "description VARCHAR(1000) NOT NULL DEFAULT '',"
                    + "duration_minutes INT NOT NULL DEFAULT 30,"
                    + "is_active BOOLEAN NOT NULL DEFAULT TRUE,"
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS exam_questions ("
                    + "exam_id INT NOT NULL,"
                    + "question_id INT NOT NULL,"
                    + "question_order INT NOT NULL DEFAULT 0,"
                    + "PRIMARY KEY (exam_id, question_id),"
                    + "CONSTRAINT fk_exam_questions_exam FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE,"
                    + "CONSTRAINT fk_exam_questions_question FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        }

        if (!columnExists(connection, "exam_results", "exam_id")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE exam_results ADD COLUMN exam_id INT NULL" + (postgres ? "" : " AFTER student_id"));
            }
        }
        if (!columnExists(connection, "exam_results", "exam_title")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE exam_results ADD COLUMN exam_title VARCHAR(160) NULL" + (postgres ? "" : " AFTER exam_id"));
            }
        }
        if (!columnExists(connection, "exam_results", "admin_deleted")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE exam_results ADD COLUMN admin_deleted BOOLEAN NOT NULL DEFAULT FALSE");
            }
        }

        int questionCount = count(connection, "SELECT COUNT(*) FROM questions");
        int unassignedResults = count(connection, "SELECT COUNT(*) FROM exam_results "
                + "WHERE exam_id IS NULL AND (exam_title IS NULL OR exam_title='')");
        int examCount = count(connection, "SELECT COUNT(*) FROM exams");
        boolean needsLegacyExam = unassignedResults > 0 || (!examsTableExisted && questionCount > 0);
        if (examCount == 0 && needsLegacyExam) {
            insertDefaultExam(connection);
            examCount = 1;
        }

        if (unassignedResults > 0) {
            if (examCount == 0) {
                insertDefaultExam(connection);
                examCount = 1;
            }
            int defaultExamId = firstExamId(connection);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE exam_results SET exam_id=? WHERE exam_id IS NULL AND (exam_title IS NULL OR exam_title='')")) {
                statement.setInt(1, defaultExamId);
                statement.executeUpdate();
            }
            addUnassignedQuestionsToDefaultExam(connection, defaultExamId);
        } else if (!examsTableExisted && questionCount > 0) {
            addUnassignedQuestionsToDefaultExam(connection, firstExamId(connection));
        }

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(postgres
                    ? "UPDATE exam_results r SET exam_title=e.title FROM exams e WHERE e.id=r.exam_id AND (r.exam_title IS NULL OR r.exam_title='')"
                    : "UPDATE exam_results r JOIN exams e ON e.id=r.exam_id SET r.exam_title=e.title WHERE r.exam_title IS NULL OR r.exam_title=''");
        }

        if (!hasIndex(connection, "exam_results", "idx_exam_results_exam")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE INDEX idx_exam_results_exam ON exam_results(exam_id)");
            }
        }
        if (!columnIsNullable(connection, "exam_results", "exam_id")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(postgres ? "ALTER TABLE exam_results ALTER COLUMN exam_id DROP NOT NULL"
                        : "ALTER TABLE exam_results MODIFY exam_id INT NULL");
            }
        }
        if (hasForeignKey(connection, "exam_results", "fk_result_exam")
                && !foreignKeySetsNull(connection, "exam_results", "fk_result_exam")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(postgres ? "ALTER TABLE exam_results DROP CONSTRAINT fk_result_exam"
                        : "ALTER TABLE exam_results DROP FOREIGN KEY fk_result_exam");
            }
        }
        if (!hasForeignKey(connection, "exam_results", "fk_result_exam")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE exam_results ADD CONSTRAINT fk_result_exam "
                        + "FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE SET NULL");
            }
        }
    }

    private void insertDefaultExam(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO exams(title,description,duration_minutes,is_active) VALUES(?,?,30,TRUE)")) {
            statement.setString(1, "General Examination");
            statement.setString(2, "Migrated from the original shared question bank.");
            statement.executeUpdate();
        }
    }

    private void addUnassignedQuestionsToDefaultExam(Connection connection, int examId) throws SQLException {
        boolean postgres = Database.isPostgres(connection);
        try (PreparedStatement statement = connection.prepareStatement(
                (postgres ? "INSERT INTO " : "INSERT IGNORE INTO ") + "exam_questions(exam_id,question_id,question_order) "
                        + "SELECT ?,id,id FROM questions ORDER BY id" + (postgres ? " ON CONFLICT (exam_id,question_id) DO NOTHING" : ""))) {
            statement.setInt(1, examId);
            statement.executeUpdate();
        }
    }

    private int firstExamId(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT id FROM exams ORDER BY id LIMIT 1")) {
            if (!result.next()) throw new SQLException("No exam is available for legacy results.");
            return result.getInt(1);
        }
    }

    private int count(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getInt(1);
        }
    }

    private boolean tableExists(Connection c, String table) throws SQLException {
        DatabaseMetaData metadata = c.getMetaData();
        try (ResultSet rows = metadata.getTables(c.getCatalog(), schemaPattern(c), "%", new String[]{"TABLE"})) {
            while (rows.next()) if (table.equalsIgnoreCase(rows.getString("TABLE_NAME"))) return true;
        }
        return false;
    }

    private boolean columnExists(Connection c, String table, String column) throws SQLException {
        try (ResultSet rows = c.getMetaData().getColumns(c.getCatalog(), schemaPattern(c), table, "%")) {
            while (rows.next()) if (column.equalsIgnoreCase(rows.getString("COLUMN_NAME"))) return true;
        }
        return false;
    }

    private boolean columnIsNullable(Connection c, String table, String column) throws SQLException {
        try (ResultSet rows = c.getMetaData().getColumns(c.getCatalog(), schemaPattern(c), table, "%")) {
            while (rows.next()) {
                if (column.equalsIgnoreCase(rows.getString("COLUMN_NAME"))) {
                    return rows.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls;
                }
            }
        }
        throw new SQLException("Missing required column " + table + "." + column);
    }

    private boolean hasIndex(Connection c, String table, String index) throws SQLException {
        try (ResultSet rows = c.getMetaData().getIndexInfo(c.getCatalog(), schemaPattern(c), table, false, false)) {
            while (rows.next()) if (index.equalsIgnoreCase(rows.getString("INDEX_NAME"))) return true;
        }
        return false;
    }

    private boolean hasForeignKey(Connection c, String table, String foreignKey) throws SQLException {
        try (ResultSet rows = c.getMetaData().getImportedKeys(c.getCatalog(), schemaPattern(c), table)) {
            while (rows.next()) if (foreignKey.equalsIgnoreCase(rows.getString("FK_NAME"))) return true;
        }
        return false;
    }

    private boolean foreignKeySetsNull(Connection c, String table, String foreignKey) throws SQLException {
        try (ResultSet rows = c.getMetaData().getImportedKeys(c.getCatalog(), schemaPattern(c), table)) {
            while (rows.next()) {
                if (foreignKey.equalsIgnoreCase(rows.getString("FK_NAME"))) {
                    return rows.getShort("DELETE_RULE") == DatabaseMetaData.importedKeySetNull;
                }
            }
        }
        return false;
    }

    private String schemaPattern(Connection connection) throws SQLException {
        return Database.isPostgres(connection) ? connection.getSchema() : null;
    }
}
