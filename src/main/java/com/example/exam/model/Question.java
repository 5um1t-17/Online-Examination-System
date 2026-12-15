package com.example.exam.model;

public class Question implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private int id; private String text, optionA, optionB, optionC, optionD, correctOption; private int marks;
    public Question() {}
    public Question(int id, String text, String optionA, String optionB, String optionC, String optionD, String correctOption, int marks) {
        this.id=id; this.text=text; this.optionA=optionA; this.optionB=optionB; this.optionC=optionC; this.optionD=optionD; this.correctOption=correctOption; this.marks=marks;
    }
    public int getId(){return id;} public void setId(int v){id=v;} public String getText(){return text;} public void setText(String v){text=v;}
    public String getOptionA(){return optionA;} public void setOptionA(String v){optionA=v;} public String getOptionB(){return optionB;} public void setOptionB(String v){optionB=v;}
    public String getOptionC(){return optionC;} public void setOptionC(String v){optionC=v;} public String getOptionD(){return optionD;} public void setOptionD(String v){optionD=v;}
    public String getCorrectOption(){return correctOption;} public void setCorrectOption(String v){correctOption=v;} public int getMarks(){return marks;} public void setMarks(int v){marks=v;}
}
