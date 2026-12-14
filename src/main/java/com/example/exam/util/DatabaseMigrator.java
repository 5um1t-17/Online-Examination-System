package com.example.exam.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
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
            migrate(connection);
            event.getServletContext().log("Exam and retake database migration completed.");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not prepare the exam tables. Check the database configuration.", e);
        }
    }

    private void migrate(Connection connection) throws SQLException {
        boolean examsTableExisted = tableExists(connection, "exams");
        try (Statement statement = connection.createStatement()) {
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
                statement.executeUpdate("ALTER TABLE exam_results ADD COLUMN exam_id INT NULL AFTER student_id");
            }
        }
        if (!columnExists(connection, "exam_results", "exam_title")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE exam_results ADD COLUMN exam_title VARCHAR(160) NULL AFTER exam_id");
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
            statement.executeUpdate("UPDATE exam_results r JOIN exams e ON e.id=r.exam_id "
                    + "SET r.exam_title=e.title WHERE r.exam_title IS NULL OR r.exam_title=''");
        }

        if (!hasIndex(connection, "exam_results", "idx_exam_results_exam")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE INDEX idx_exam_results_exam ON exam_results(exam_id)");
            }
        }
        if (!columnIsNullable(connection, "exam_results", "exam_id")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE exam_results MODIFY exam_id INT NULL");
            }
        }
        if (hasForeignKey(connection, "exam_results", "fk_result_exam")
                && !foreignKeySetsNull(connection, "exam_results", "fk_result_exam")) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("ALTER TABLE exam_results DROP FOREIGN KEY fk_result_exam");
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
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT IGNORE INTO exam_questions(exam_id,question_id,question_order) "
                        + "SELECT ?,id,id FROM questions ORDER BY id")) {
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
        try (ResultSet rows = metadata.getTables(c.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (rows.next()) if (table.equalsIgnoreCase(rows.getString("TABLE_NAME"))) return true;
        }
        return false;
    }

    private boolean columnExists(Connection c, String table, String column) throws SQLException {
        try (ResultSet rows = c.getMetaData().getColumns(c.getCatalog(), null, table, "%")) {
            while (rows.next()) if (column.equalsIgnoreCase(rows.getString("COLUMN_NAME"))) return true;
        }
        return false;
    }

    private boolean columnIsNullable(Connection c, String table, String column) throws SQLException {
        try (ResultSet rows = c.getMetaData().getColumns(c.getCatalog(), null, table, "%")) {
            while (rows.next()) {
                if (column.equalsIgnoreCase(rows.getString("COLUMN_NAME"))) {
                    return rows.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls;
                }
            }
        }
        throw new SQLException("Missing required column " + table + "." + column);
    }

    private boolean hasIndex(Connection c, String table, String index) throws SQLException {
        try (ResultSet rows = c.getMetaData().getIndexInfo(c.getCatalog(), null, table, false, false)) {
            while (rows.next()) if (index.equalsIgnoreCase(rows.getString("INDEX_NAME"))) return true;
        }
        return false;
    }

    private boolean hasForeignKey(Connection c, String table, String foreignKey) throws SQLException {
        try (ResultSet rows = c.getMetaData().getImportedKeys(c.getCatalog(), null, table)) {
            while (rows.next()) if (foreignKey.equalsIgnoreCase(rows.getString("FK_NAME"))) return true;
        }
        return false;
    }

    private boolean foreignKeySetsNull(Connection c, String table, String foreignKey) throws SQLException {
        try (ResultSet rows = c.getMetaData().getImportedKeys(c.getCatalog(), null, table)) {
            while (rows.next()) {
                if (foreignKey.equalsIgnoreCase(rows.getString("FK_NAME"))) {
                    return rows.getShort("DELETE_RULE") == DatabaseMetaData.importedKeySetNull;
                }
            }
        }
        return false;
    }
}
