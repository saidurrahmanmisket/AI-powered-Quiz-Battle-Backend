package com.quizbattle.dto;

/** Answer submission from the client. */
public class AnswerSubmitDto {
    private Long questionId;
    private String selectedOption; // "A", "B", "C", or "D"

    public AnswerSubmitDto() {}

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }
    public String getSelectedOption() { return selectedOption; }
    public void setSelectedOption(String selectedOption) { this.selectedOption = selectedOption; }
}
