package com.example.exam.dao;

import com.example.exam.model.Exam;
import com.example.exam.model.Question;
import com.example.exam.util.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ExamDao {
    private static final String EXAM_FIELDS = "e.id,e.title,e.description,e.duration_minutes,e.is_active";

    public List<Exam> all() throws SQLException {
        String sql = "SELECT " + EXAM_FIELDS + ",COUNT(DISTINCT eq.question_id) AS question_count,COUNT(DISTINCT r.id) AS attempt_count "
                + "FROM exams e LEFT JOIN exam_questions eq ON eq.exam_id=e.id "
                + "LEFT JOIN exam_results r ON r.exam_id=e.id GROUP BY e.id ORDER BY e.created_at DESC,e.id DESC";
        return queryExams(sql, null);
    }

    public List<Exam> activeForStudent(int studentId) throws SQLException {
        String sql = "SELECT " + EXAM_FIELDS + ",COUNT(DISTINCT eq.question_id) AS question_count,"
                + "COUNT(DISTINCT r.id) AS attempt_count FROM exams e "
                + "LEFT JOIN exam_questions eq ON eq.exam_id=e.id "
                + "LEFT JOIN exam_results r ON r.exam_id=e.id AND r.student_id=? "
                + "WHERE e.is_active=TRUE AND EXISTS (SELECT 1 FROM exam_questions available_eq WHERE available_eq.exam_id=e.id) "
                + "GROUP BY e.id ORDER BY e.created_at DESC,e.id DESC";
        return queryExams(sql, studentId);
    }

    private List<Exam> queryExams(String sql, Integer studentId) throws SQLException {
        List<Exam> exams = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (studentId != null) statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) exams.add(map(result));
            }
        }
        return exams;
    }

    public Exam find(int id) throws SQLException {
        String sql = "SELECT " + EXAM_FIELDS + ",COUNT(DISTINCT eq.question_id) AS question_count,"
                + "COUNT(DISTINCT r.id) AS attempt_count FROM exams e "
                + "LEFT JOIN exam_questions eq ON eq.exam_id=e.id "
                + "LEFT JOIN exam_results r ON r.exam_id=e.id WHERE e.id=? GROUP BY e.id";
        List<Exam> found = queryExams(sql, id);
        return found.isEmpty() ? null : found.get(0);
    }

    public List<Integer> questionIds(int examId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT question_id FROM exam_questions WHERE exam_id=? ORDER BY question_order,question_id")) {
            statement.setInt(1, examId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) ids.add(result.getInt(1));
            }
        }
        return ids;
    }

    public int save(Exam exam, List<Integer> questionIds) throws SQLException {
        return save(exam, questionIds, List.of());
    }

    public int save(Exam exam, List<Integer> questionIds, List<Question> newQuestions) throws SQLException {
        return save(exam, questionIds, newQuestions, List.of());
    }

    public int save(Exam exam, List<Integer> questionIds, List<Question> newQuestions,
                    List<Question> editedQuestions) throws SQLException {
        Set<Integer> uniqueIds = new LinkedHashSet<>(questionIds);
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int examId = exam.getId();
                if (examId > 0) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE exams SET title=?,description=?,duration_minutes=?,is_active=? WHERE id=?")) {
                        bindExam(statement, exam);
                        statement.setInt(5, examId);
                        if (statement.executeUpdate() != 1) throw new SQLException("The exam was not found.");
                    }
                    try (PreparedStatement statement = connection.prepareStatement(
                            "DELETE FROM exam_questions WHERE exam_id=?")) {
                        statement.setInt(1, examId);
                        statement.executeUpdate();
                    }
                } else {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO exams(title,description,duration_minutes,is_active) VALUES(?,?,?,?)",
                            Statement.RETURN_GENERATED_KEYS)) {
                        bindExam(statement, exam);
                        statement.executeUpdate();
                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("The exam ID was not returned.");
                            examId = keys.getInt(1);
                        }
                    }
                }

                String updateQuestionSql = "UPDATE questions SET question_text=?,option_a=?,option_b=?,option_c=?,option_d=?,correct_option=?,marks=? WHERE id=?";
                try (PreparedStatement statement = connection.prepareStatement(updateQuestionSql)) {
                    for (Question question : editedQuestions) {
                        statement.setString(1, question.getText());
                        statement.setString(2, question.getOptionA());
                        statement.setString(3, question.getOptionB());
                        statement.setString(4, question.getOptionC());
                        statement.setString(5, question.getOptionD());
                        statement.setString(6, question.getCorrectOption());
                        statement.setInt(7, question.getMarks());
                        statement.setInt(8, question.getId());
                        if (statement.executeUpdate() != 1) throw new SQLException("An edited question no longer exists.");
                    }
                }

                String createQuestionSql = "INSERT INTO questions(question_text,option_a,option_b,option_c,option_d,correct_option,marks) VALUES(?,?,?,?,?,?,?)";
                for (Question question : newQuestions) {
                    try (PreparedStatement statement = connection.prepareStatement(createQuestionSql, Statement.RETURN_GENERATED_KEYS)) {
                        statement.setString(1, question.getText());
                        statement.setString(2, question.getOptionA());
                        statement.setString(3, question.getOptionB());
                        statement.setString(4, question.getOptionC());
                        statement.setString(5, question.getOptionD());
                        statement.setString(6, question.getCorrectOption());
                        statement.setInt(7, question.getMarks());
                        statement.executeUpdate();
                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("The new question ID was not returned.");
                            uniqueIds.add(keys.getInt(1));
                        }
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO exam_questions(exam_id,question_id,question_order) VALUES(?,?,?)")) {
                    int order = 1;
                    for (int questionId : uniqueIds) {
                        statement.setInt(1, examId);
                        statement.setInt(2, questionId);
                        statement.setInt(3, order++);
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
                return examId;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private void bindExam(PreparedStatement statement, Exam exam) throws SQLException {
        statement.setString(1, exam.getTitle());
        statement.setString(2, exam.getDescription());
        statement.setInt(3, exam.getDurationMinutes());
        statement.setBoolean(4, exam.isActive());
    }

    public void delete(int examId) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id FROM exams WHERE id=? FOR UPDATE")) {
                    statement.setInt(1, examId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("The exam was not found.");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM exams WHERE id=?")) {
                    statement.setInt(1, examId);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private Exam map(ResultSet result) throws SQLException {
        return new Exam(result.getInt("id"), result.getString("title"), result.getString("description"),
                result.getInt("duration_minutes"), result.getBoolean("is_active"),
                result.getInt("question_count"), result.getInt("attempt_count"));
    }
}
