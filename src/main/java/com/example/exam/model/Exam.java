package com.example.exam.model;

public class Exam {
    private int id;
    private String title;
    private String description;
    private int durationMinutes;
    private boolean active;
    private int questionCount;
    private int attemptCount;

    public Exam(int id, String title, String description, int durationMinutes, boolean active,
                int questionCount, int attemptCount) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.durationMinutes = durationMinutes;
        this.active = active;
        this.questionCount = questionCount;
        this.attemptCount = attemptCount;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getQuestionCount() { return questionCount; }
    public int getAttemptCount() { return attemptCount; }
}
