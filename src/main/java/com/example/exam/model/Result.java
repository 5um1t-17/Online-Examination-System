package com.example.exam.model;

import java.sql.Timestamp;

public class Result {
    private final int id;
    private final Integer examId;
    private final int score;
    private final int total;
    private final String examTitle;
    private final String studentName;
    private final Timestamp submittedAt;
    private final boolean deletedByAdmin;

    public Result(int id, Integer examId, String examTitle, String studentName, int score, int total,
                  Timestamp submittedAt, boolean deletedByAdmin) {
        this.id = id;
        this.examId = examId;
        this.examTitle = examTitle;
        this.studentName = studentName;
        this.score = score;
        this.total = total;
        this.submittedAt = submittedAt;
        this.deletedByAdmin = deletedByAdmin;
    }

    public int getId() { return id; }
    public Integer getExamId() { return examId; }
    public String getExamTitle() { return examTitle; }
    public String getStudentName() { return studentName; }
    public int getScore() { return score; }
    public int getTotal() { return total; }
    public Timestamp getSubmittedAt() { return submittedAt; }
    public boolean isDeletedByAdmin() { return deletedByAdmin; }
}
