package com.example.exam.dao;

import com.example.exam.model.Question;
import com.example.exam.util.Database;
import java.sql.*;
import java.util.*;

public class QuestionDao {
    private static final String FIELDS="id,question_text,option_a,option_b,option_c,option_d,correct_option,marks";
    public List<Question> all() throws SQLException {List<Question> rows=new ArrayList<>();try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT "+FIELDS+" FROM questions ORDER BY id DESC");ResultSet r=p.executeQuery()){while(r.next())rows.add(map(r));}return rows;}
    public List<Question> forExam() throws SQLException {List<Question> rows=new ArrayList<>();try(Connection c=Database.getConnection()){String random=Database.isPostgres(c)?"RANDOM()":"RAND()";try(PreparedStatement p=c.prepareStatement("SELECT "+FIELDS+" FROM questions ORDER BY "+random+" LIMIT 10");ResultSet r=p.executeQuery()){while(r.next())rows.add(map(r));}}return rows;}
    public List<Question> forExam(int examId) throws SQLException {List<Question> rows=new ArrayList<>();String sql="SELECT q."+FIELDS.replace(",",",q.")+" FROM exam_questions eq JOIN questions q ON q.id=eq.question_id WHERE eq.exam_id=? ORDER BY eq.question_order,eq.question_id";try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,examId);try(ResultSet r=p.executeQuery()){while(r.next())rows.add(map(r));}}return rows;}
    public Question find(int id) throws SQLException {try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT "+FIELDS+" FROM questions WHERE id=?")){p.setInt(1,id);try(ResultSet r=p.executeQuery()){return r.next()?map(r):null;}}}
    public void save(Question q) throws SQLException {String sql=q.getId()>0?"UPDATE questions SET question_text=?,option_a=?,option_b=?,option_c=?,option_d=?,correct_option=?,marks=? WHERE id=?":"INSERT INTO questions(question_text,option_a,option_b,option_c,option_d,correct_option,marks) VALUES(?,?,?,?,?,?,?)";try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){bind(p,q);if(q.getId()>0)p.setInt(8,q.getId());p.executeUpdate();}}
    public void delete(int id) throws SQLException {try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM questions WHERE id=?")){p.setInt(1,id);p.executeUpdate();}}
    private void bind(PreparedStatement p,Question q)throws SQLException{p.setString(1,q.getText());p.setString(2,q.getOptionA());p.setString(3,q.getOptionB());p.setString(4,q.getOptionC());p.setString(5,q.getOptionD());p.setString(6,q.getCorrectOption());p.setInt(7,q.getMarks());}
    private Question map(ResultSet r)throws SQLException{return new Question(r.getInt("id"),r.getString("question_text"),r.getString("option_a"),r.getString("option_b"),r.getString("option_c"),r.getString("option_d"),r.getString("correct_option"),r.getInt("marks"));}
}
