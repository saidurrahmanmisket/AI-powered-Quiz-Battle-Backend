package com.quizbattle.model;

import java.util.Random;

/** Represents an AI bot player. Evaluated server-side only. */
public class BotPlayer {

    private static final String[] BOT_NAMES = {
        "AlphaBot", "ByteSlayer", "NeuralX", "QuantumQ", "SkyNET",
        "CipherBot", "DataDroid", "HyperMind", "OmegaAI", "NovaSpark"
    };

    private final String username;
    /** Probability of answering correctly (0.0 – 1.0) */
    private final double accuracy;
    /** Delay before answering (ms) */
    private final int answerDelayMs;

    private static final Random RNG = new Random();

    public BotPlayer(int index) {
        String name = BOT_NAMES[index % BOT_NAMES.length];
        this.username      = "🤖 " + name;
        this.accuracy      = 0.65 + RNG.nextDouble() * 0.20; // 65-85%
        this.answerDelayMs = 2000 + RNG.nextInt(6000);        // 2-8 s
    }

    public String getUsername()      { return username; }
    public double getAccuracy()      { return accuracy; }
    public int getAnswerDelayMs()    { return answerDelayMs; }

    /** Returns the answer this bot gives for the provided correct option. */
    public String decideAnswer(String correctOption) {
        if (RNG.nextDouble() < accuracy) {
            return correctOption;
        }
        // Pick a random wrong option
        String[] options = {"A", "B", "C", "D"};
        String wrong;
        do {
            wrong = options[RNG.nextInt(4)];
        } while (wrong.equals(correctOption));
        return wrong;
    }
}
