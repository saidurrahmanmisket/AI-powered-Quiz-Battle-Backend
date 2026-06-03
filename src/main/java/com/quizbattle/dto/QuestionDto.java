package com.quizbattle.dto;

import java.util.Map;

/** Question DTO - NEVER includes the correct answer. */
public class QuestionDto {
    private Long id;
    private String text;
    private Map<String, String> options; // A->text, B->text, C->text, D->text
    private String category;
    private int questionNumber;
    private int totalQuestions;
    private int timeLimitSeconds;

    public QuestionDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public Map<String, String> getOptions() { return options; }
    public void setOptions(Map<String, String> options) { this.options = options; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getQuestionNumber() { return questionNumber; }
    public void setQuestionNumber(int questionNumber) { this.questionNumber = questionNumber; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public int getTimeLimitSeconds() { return timeLimitSeconds; }
    public void setTimeLimitSeconds(int timeLimitSeconds) { this.timeLimitSeconds = timeLimitSeconds; }
}
