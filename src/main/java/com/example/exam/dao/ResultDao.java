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
    public int save(int examId, String fallbackExamTitle, int studentId, int score, int total, Map<Integer, String> answers,
                    List<Question> questions) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Integer savedExamId = null;
                String savedExamTitle = fallbackExamTitle;
                try (PreparedStatement examStatement = connection.prepareStatement(
                        "SELECT id,title FROM exams WHERE id=? FOR UPDATE")) {
                    examStatement.setInt(1, examId);
                    try (ResultSet examRow = examStatement.executeQuery()) {
                        if (examRow.next()) {
                            savedExamId = examRow.getInt("id");
                            savedExamTitle = examRow.getString("title");
                        }
                    }
                }
                int resultId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO exam_results(exam_id,exam_title,student_id,score,total_marks) VALUES(?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    if (savedExamId == null) statement.setNull(1, java.sql.Types.INTEGER);
                    else statement.setInt(1, savedExamId);
                    statement.setString(2, savedExamTitle == null ? "Deleted by admin" : savedExamTitle);
                    statement.setInt(3, studentId);
                    statement.setInt(4, score);
                    statement.setInt(5, total);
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

    public List<Result> forStudent(int studentId) throws SQLException {
        String sql = "SELECT r.id,r.exam_id,COALESCE(r.exam_title,e.title,'Deleted by admin') AS exam_title,s.name,r.score,r.total_marks,r.submitted_at,r.admin_deleted "
                + "FROM exam_results r LEFT JOIN exams e ON e.id=r.exam_id JOIN students s ON s.id=r.student_id "
                + "WHERE r.student_id=? ORDER BY r.submitted_at DESC,r.id DESC";
        List<Result> rows = new ArrayList<>();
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
        String sql = "SELECT r.id,r.exam_id,COALESCE(r.exam_title,e.title,'Deleted by admin') AS exam_title,s.name,r.score,r.total_marks,r.submitted_at,r.admin_deleted "
                + "FROM exam_results r LEFT JOIN exams e ON e.id=r.exam_id JOIN students s ON s.id=r.student_id "
                + "ORDER BY r.submitted_at DESC,r.id DESC";
        List<Result> rows = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) rows.add(readResult(result));
        }
        return rows;
    }

    public Result find(int resultId) throws SQLException {
        String sql = "SELECT r.id,r.exam_id,COALESCE(r.exam_title,e.title,'Deleted by admin') AS exam_title,s.name,r.score,r.total_marks,r.submitted_at,r.admin_deleted "
                + "FROM exam_results r LEFT JOIN exams e ON e.id=r.exam_id JOIN students s ON s.id=r.student_id WHERE r.id=?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, resultId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readResult(result) : null;
            }
        }
    }

    public void deleteByAdmin(int resultId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE exam_results SET admin_deleted=TRUE WHERE id=? AND admin_deleted=FALSE")) {
            statement.setInt(1, resultId);
            if (statement.executeUpdate() != 1) throw new SQLException("That attempt was already deleted or no longer exists.");
        }
    }

    private Result readResult(ResultSet result) throws SQLException {
        int examId = result.getInt(2);
        Integer savedExamId = result.wasNull() ? null : examId;
        return new Result(result.getInt(1), savedExamId, result.getString(3), result.getString(4),
                result.getInt(5), result.getInt(6), result.getTimestamp(7), result.getBoolean(8));
    }

    public List<Map<String, Object>> answers(int resultId) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        String sql = "SELECT question_text,option_a,option_b,option_c,option_d,selected_option,correct_option,is_correct "
                + "FROM result_answers WHERE result_id=? ORDER BY id";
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
