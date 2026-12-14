package com.example.exam.dao;

import com.example.exam.model.Question;
import com.example.exam.model.Result;
import com.example.exam.util.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResultDao {
    public boolean hasAttempt(int studentId) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return hasAttempt(connection, studentId);
        }
    }

    private boolean hasAttempt(Connection connection, int studentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM exam_results WHERE student_id=? LIMIT 1")) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public int save(int studentId, int score, int total, Map<Integer, String> answers,
                    List<Question> questions) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                lockStudent(connection, studentId);
                if (hasAttempt(connection, studentId)) {
                    throw new SQLException("This student has already submitted an exam.", "23000");
                }

                int resultId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO exam_results(student_id,score,total_marks) VALUES(?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, studentId);
                    statement.setInt(2, score);
                    statement.setInt(3, total);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("The exam result ID was not returned.");
                        resultId = keys.getInt(1);
                    }
                }

                String sql = "INSERT INTO result_answers(result_id,question_id,question_text,option_a,option_b,option_c,option_d,selected_option,correct_option,is_correct) VALUES(?,?,?,?,?,?,?,?,?,?)";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    for (Question question : questions) {
                        String selected = answers.get(question.getId());
                        statement.setInt(1, resultId);
                        statement.setInt(2, question.getId());
                        statement.setString(3, question.getText());
                        statement.setString(4, question.getOptionA());
                        statement.setString(5, question.getOptionB());
                        statement.setString(6, question.getOptionC());
                        statement.setString(7, question.getOptionD());
                        statement.setString(8, selected);
                        statement.setString(9, question.getCorrectOption());
                        statement.setBoolean(10, question.getCorrectOption().equals(selected));
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }

                connection.commit();
                return resultId;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private void lockStudent(Connection connection, int studentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM students WHERE id=? FOR UPDATE")) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("The student account no longer exists.");
            }
        }
    }

    public List<Result> forStudent(int studentId) throws SQLException {
        List<Result> rows = new ArrayList<>();
        String sql = "SELECT r.id,s.name,r.score,r.total_marks,r.submitted_at FROM exam_results r JOIN students s ON s.id=r.student_id WHERE r.student_id=? ORDER BY r.submitted_at DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) rows.add(readResult(result));
            }
        }
        return rows;
    }

    public List<Result> all() throws SQLException {
        List<Result> rows = new ArrayList<>();
        String sql = "SELECT r.id,s.name,r.score,r.total_marks,r.submitted_at FROM exam_results r JOIN students s ON s.id=r.student_id ORDER BY r.submitted_at DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) rows.add(readResult(result));
        }
        return rows;
    }

    private Result readResult(ResultSet result) throws SQLException {
        return new Result(result.getInt(1), result.getString(2), result.getInt(3),
                result.getInt(4), result.getTimestamp(5));
    }

    public List<Map<String, Object>> answers(int resultId) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        String sql = "SELECT question_text,option_a,option_b,option_c,option_d,selected_option,correct_option,is_correct FROM result_answers WHERE result_id=? ORDER BY id";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, resultId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Map<String, Object> answer = new HashMap<>();
                    answer.put("text", result.getString(1));
                    answer.put("A", result.getString(2));
                    answer.put("B", result.getString(3));
                    answer.put("C", result.getString(4));
                    answer.put("D", result.getString(5));
                    answer.put("selected", result.getString(6));
                    answer.put("correct", result.getString(7));
                    answer.put("isCorrect", result.getBoolean(8));
                    rows.add(answer);
                }
            }
        }
        return rows;
    }
}
