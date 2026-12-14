package com.example.exam.model;

import java.sql.Timestamp;
public class Result {
    private int id, score, total; private String studentName; private Timestamp submittedAt;
    public Result(int id, String studentName, int score, int total, Timestamp submittedAt){this.id=id;this.studentName=studentName;this.score=score;this.total=total;this.submittedAt=submittedAt;}
    public int getId(){return id;} public String getStudentName(){return studentName;} public int getScore(){return score;} public int getTotal(){return total;} public Timestamp getSubmittedAt(){return submittedAt;}
}
