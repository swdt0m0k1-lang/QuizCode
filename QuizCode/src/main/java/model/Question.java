package model;

public class Question {

    private int id;
    private String level;   // ★ int → String
    private String questionText;

    public Question(int id, String level, String questionText) {
        this.id = id;
        this.level = level;
        this.questionText = questionText;
    }

    public int getId() {
        return id;
    }

    public String getLevel() {
        return level;
    }

    public String getQuestionText() {
        return questionText;
    }
}
