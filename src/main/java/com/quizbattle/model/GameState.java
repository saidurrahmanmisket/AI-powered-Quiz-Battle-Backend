package com.quizbattle.model;

import com.quizbattle.entity.Question;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * In-memory game state for an active battle.
 * NOT persisted during the game loop.
 */
public class GameState {

    public static final int QUESTION_TIME_MS   = 10_000;
    public static final int SCORE_CORRECT      = 100;
    public static final int SCORE_SPEED_MAX    = 50;
    public static final int TOTAL_QUESTIONS    = 10;
    public static final int PRE_GAME_COUNTDOWN = 3; // seconds before first question

    private final String roomId;
    private final List<String> humanPlayers;   // human usernames (original order)
    private final List<String> botUsernames;   // bot usernames
    private final List<Question> questions;    // shuffled subset

    private int currentQuestionIndex = -1;
    private volatile long questionStartTime   = 0;
    private volatile boolean questionActive   = false;
    private volatile boolean gameActive       = false;

    /** username → submitted answer ("A","B","C","D") this round */
    private final Map<String, String> roundAnswers = new ConcurrentHashMap<>();
    /** username → total score */
    private final Map<String, Integer> scores      = new ConcurrentHashMap<>();
    /** usernames of eliminated players */
    private final Set<String> eliminated           = ConcurrentHashMap.newKeySet();
    /** prevent double-processing a round */
    private final AtomicBoolean roundProcessing    = new AtomicBoolean(false);

    public GameState(String roomId, List<String> humanPlayers,
                     List<String> botUsernames, List<Question> questions) {
        this.roomId        = roomId;
        this.humanPlayers  = new ArrayList<>(humanPlayers);
        this.botUsernames  = new ArrayList<>(botUsernames);
        this.questions     = questions;
        // init scores at 0
        humanPlayers.forEach(p -> scores.put(p, 0));
        botUsernames.forEach(b -> scores.put(b, 0));
    }

    /* ---- accessors ---- */

    public String getRoomId()                   { return roomId; }
    public List<String> getHumanPlayers()       { return Collections.unmodifiableList(humanPlayers); }
    public List<String> getBotUsernames()       { return Collections.unmodifiableList(botUsernames); }
    public List<Question> getQuestions()        { return questions; }
    public int getCurrentQuestionIndex()        { return currentQuestionIndex; }
    public void setCurrentQuestionIndex(int i)  { this.currentQuestionIndex = i; }
    public Question getCurrentQuestion()        { return currentQuestionIndex >= 0 && currentQuestionIndex < questions.size() ? questions.get(currentQuestionIndex) : null; }
    public long getQuestionStartTime()          { return questionStartTime; }
    public void setQuestionStartTime(long t)    { this.questionStartTime = t; }
    public boolean isQuestionActive()           { return questionActive; }
    public void setQuestionActive(boolean q)    { this.questionActive = q; }
    public boolean isGameActive()               { return gameActive; }
    public void setGameActive(boolean g)        { this.gameActive = g; }
    public Map<String, String> getRoundAnswers(){ return roundAnswers; }
    public Map<String, Integer> getScores()     { return scores; }
    public Set<String> getEliminated()          { return eliminated; }
    public AtomicBoolean getRoundProcessing()   { return roundProcessing; }

    /** All participants (humans + bots) */
    public List<String> getAllPlayers() {
        List<String> all = new ArrayList<>(humanPlayers);
        all.addAll(botUsernames);
        return all;
    }

    /** Players still alive (not eliminated) */
    public List<String> getAlivePlayers() {
        List<String> alive = new ArrayList<>();
        for (String p : getAllPlayers()) {
            if (!eliminated.contains(p)) alive.add(p);
        }
        return alive;
    }

    /** Alive human players (not bots) */
    public List<String> getAliveHumans() {
        List<String> alive = new ArrayList<>();
        for (String p : humanPlayers) {
            if (!eliminated.contains(p)) alive.add(p);
        }
        return alive;
    }

    public boolean hasMoreQuestions() {
        return currentQuestionIndex + 1 < questions.size();
    }

    public void clearRoundAnswers() {
        roundAnswers.clear();
        roundProcessing.set(false);
    }
}
