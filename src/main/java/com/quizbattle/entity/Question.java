package com.quizbattle.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String text;

    @Column(nullable = false, length = 200) private String optionA;
    @Column(nullable = false, length = 200) private String optionB;
    @Column(nullable = false, length = 200) private String optionC;
    @Column(nullable = false, length = 200) private String optionD;

    /** Correct option: "A", "B", "C", or "D" */
    @Column(nullable = false, length = 1)
    private String correctOption;

    @Column(length = 50)
    private String category;

    @Column(length = 20)
    private String difficulty; // EASY, MEDIUM, HARD

    public Question() {}

    public Question(String text, String a, String b, String c, String d,
                    String correct, String category, String difficulty) {
        this.text = text;
        this.optionA = a; this.optionB = b; this.optionC = c; this.optionD = d;
        this.correctOption = correct;
        this.category = category;
        this.difficulty = difficulty;
    }

    public Long getId() { return id; }
    public String getText() { return text; }
    public String getOptionA() { return optionA; }
    public String getOptionB() { return optionB; }
    public String getOptionC() { return optionC; }
    public String getOptionD() { return optionD; }
    public String getCorrectOption() { return correctOption; }
    public String getCategory() { return category; }
    public String getDifficulty() { return difficulty; }
}
