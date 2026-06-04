package com.quizbattle.service;

import com.quizbattle.dto.AnswerSubmitDto;
import com.quizbattle.dto.GameEventDto;
import com.quizbattle.dto.GameEventDto.EventType;
import com.quizbattle.dto.QuestionDto;
import com.quizbattle.entity.MatchHistory;
import com.quizbattle.entity.PlayerScore;
import com.quizbattle.entity.Question;
import com.quizbattle.model.BotPlayer;
import com.quizbattle.model.GameRoom;
import com.quizbattle.model.GameState;
import com.quizbattle.model.RoomStatus;
import com.quizbattle.repository.MatchHistoryRepository;
import com.quizbattle.repository.PlayerScoreRepository;
import com.quizbattle.repository.QuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

@Service
public class BattleService {

    private static final Logger log = LoggerFactory.getLogger(BattleService.class);
    private static final int MAX_PLAYERS = 4;
    private static final int MIN_PLAYERS_FOR_BOT_FILL = 1;

    private final SimpMessagingTemplate broker;
    private final QuestionRepository questionRepo;
    private final GeminiQuestionService geminiService;
    private final MatchHistoryRepository matchHistoryRepo;
    private final PlayerScoreRepository playerScoreRepo;

    /** Active game states per roomId */
    private final Map<String, GameState> activeGames = new ConcurrentHashMap<>();
    /** Active bot players per roomId */
    private final Map<String, List<BotPlayer>> roomBots = new ConcurrentHashMap<>();
    /** Executor for scheduling bot answers */
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    public BattleService(SimpMessagingTemplate broker,
                         QuestionRepository questionRepo,
                         GeminiQuestionService geminiService,
                         MatchHistoryRepository matchHistoryRepo,
                         PlayerScoreRepository playerScoreRepo) {
        this.broker           = broker;
        this.questionRepo     = questionRepo;
        this.geminiService    = geminiService;
        this.matchHistoryRepo = matchHistoryRepo;
        this.playerScoreRepo  = playerScoreRepo;
    }

    /* ═══════════════════════════════════════════
       GAME INIT
       ═══════════════════════════════════════════ */

    /** Returns true if there is an active (in-progress) game for the given room. */
    public boolean isGameActive(String roomId) {
        GameState state = activeGames.get(roomId);
        return state != null && state.isGameActive();
    }

    /**
     * Returns a snapshot of the current game state for REST polling.
     * Used by GamePage on mount to catch up after missing GAME_STARTING.
     */
    public Map<String, Object> getGameSnapshot(String roomId, GameRoom room) {
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("status", room.getStatus().name());
        snap.put("gameActive", isGameActive(roomId));

        GameState state = activeGames.get(roomId);
        if (state != null) {
            snap.put("players", state.getAllPlayers());
            snap.put("scores", state.getScores());
            snap.put("eliminated", state.getEliminated());
            snap.put("questionActive", state.isQuestionActive());
        } else {
            snap.put("players", room.getPlayers());
            snap.put("scores", Map.of());
            snap.put("eliminated", List.of());
            snap.put("questionActive", false);
        }
        return snap;
    }

    /**
     * Called by GameService when lobby countdown expires.
     * Injects bots if needed, then starts the battle.
     */
    public void prepareAndStart(GameRoom room) {
        String roomId = room.getRoomId();
        List<String> humans = new ArrayList<>(room.getPlayers());

        if (humans.isEmpty()) {
            log.info("Room {} is empty - skipping game start", roomId);
            return;
        }

        // Inject bots if fewer than 2 human players
        List<BotPlayer> bots = new ArrayList<>();
        if (humans.size() < MIN_PLAYERS_FOR_BOT_FILL + 1) {
            int botsNeeded = MAX_PLAYERS - humans.size();
            for (int i = 0; i < botsNeeded; i++) {
                bots.add(new BotPlayer(i));
            }
        }
        roomBots.put(roomId, bots);

        List<String> botNames = bots.stream().map(BotPlayer::getUsername).toList();
        List<Question> questions = fetchQuestions();
        GameState state = new GameState(roomId, humans, botNames, questions);
        state.setGameActive(true);
        activeGames.put(roomId, state);

        // Update room status
        room.setStatus(RoomStatus.PLAYING);

        // Build player list for broadcast
        List<String> allPlayers = new ArrayList<>(humans);
        allPlayers.addAll(botNames);

        // Broadcast GAME_STARTING with 3s countdown
        Map<String, Object> startPayload = new LinkedHashMap<>();
        startPayload.put("countdown", GameState.PRE_GAME_COUNTDOWN);
        startPayload.put("players", allPlayers);
        startPayload.put("botCount", bots.size());
        broadcast(roomId, new GameEventDto(EventType.GAME_STARTING, startPayload));

        log.info("Game starting in room {} with {} humans and {} bots",
                roomId, humans.size(), bots.size());

        // After PRE_GAME_COUNTDOWN seconds, push first question
        scheduler.schedule(() -> advanceQuestion(roomId),
                GameState.PRE_GAME_COUNTDOWN, TimeUnit.SECONDS);
    }

    /* ═══════════════════════════════════════════
       SCHEDULED TICK — checks for question timeouts
       ═══════════════════════════════════════════ */

    @Scheduled(fixedRate = 500)
    public void tick() {
        activeGames.forEach((roomId, state) -> {
            if (!state.isGameActive() || !state.isQuestionActive()) return;
            long elapsed = System.currentTimeMillis() - state.getQuestionStartTime();
            if (elapsed >= GameState.QUESTION_TIME_MS) {
                processRound(roomId);
            }
        });
    }

    /* ═══════════════════════════════════════════
       ANSWER SUBMISSION
       ═══════════════════════════════════════════ */

    public void submitAnswer(String roomId, String username, AnswerSubmitDto answer) {
        GameState state = activeGames.get(roomId);
        if (state == null || !state.isQuestionActive()) return;
        if (state.getEliminated().contains(username)) return;

        Question q = state.getCurrentQuestion();
        if (q == null) return;
        // NOTE: Do NOT gate on questionId — the client may send null.
        // Round context (isQuestionActive flag) is sufficient to validate.

        // Record only first answer
        state.getRoundAnswers().putIfAbsent(username, answer.getSelectedOption());

        // If all alive humans have answered, process immediately
        List<String> aliveHumans = state.getAliveHumans();
        if (state.getRoundAnswers().keySet().containsAll(aliveHumans)) {
            processRound(roomId);
        }
    }

    /* ═══════════════════════════════════════════
       ROUND PROCESSING
       ═══════════════════════════════════════════ */

    private void processRound(String roomId) {
        GameState state = activeGames.get(roomId);
        if (state == null) return;
        if (!state.getRoundProcessing().compareAndSet(false, true)) return; // already processing
        if (!state.isQuestionActive()) return;

        state.setQuestionActive(false);
        Question question = state.getCurrentQuestion();
        if (question == null) return;

        String correct = question.getCorrectOption();
        long elapsed   = System.currentTimeMillis() - state.getQuestionStartTime();
        long remaining = Math.max(0, GameState.QUESTION_TIME_MS - elapsed);

        List<Map<String, Object>> playerResults = new ArrayList<>();
        List<String> newlyEliminated = new ArrayList<>();

        for (String player : state.getAlivePlayers()) {
            String given  = state.getRoundAnswers().get(player);
            boolean correct_ = correct.equals(given);
            int points = 0;

            if (correct_) {
                int speedBonus = (int) (GameState.SCORE_SPEED_MAX * remaining / GameState.QUESTION_TIME_MS);
                points = GameState.SCORE_CORRECT + speedBonus;
                state.getScores().merge(player, points, Integer::sum);
            } else {
                // Wrong answer or timeout → eliminated
                state.getEliminated().add(player);
                newlyEliminated.add(player);
            }

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("username",   player);
            r.put("answer",     given != null ? given : "TIMEOUT");
            r.put("correct",    correct_);
            r.put("points",     points);
            r.put("totalScore", state.getScores().getOrDefault(player, 0));
            r.put("eliminated", !correct_);
            playerResults.add(r);
        }

        // Broadcast answer result WITH correct answer
        Map<String, Object> resultPayload = new LinkedHashMap<>();
        resultPayload.put("correctAnswer", correct);
        resultPayload.put("questionIndex", state.getCurrentQuestionIndex() + 1);
        resultPayload.put("playerResults", playerResults);
        broadcast(roomId, new GameEventDto(EventType.ANSWER_RESULT, resultPayload));

        // Check win condition
        List<String> alive = state.getAlivePlayers();

        if (alive.size() <= 1 || !state.hasMoreQuestions()) {
            // Reset processing flag before ending game
            state.getRoundProcessing().set(false);
            // End game after short pause
            scheduler.schedule(() -> endGame(roomId), 3, TimeUnit.SECONDS);
        } else {
            // Advance to next question after 3s (clearRoundAnswers also resets roundProcessing)
            scheduler.schedule(() -> advanceQuestion(roomId), 3, TimeUnit.SECONDS);
        }
    }

    /* ═══════════════════════════════════════════
       QUESTION BROADCAST
       ═══════════════════════════════════════════ */

    private void advanceQuestion(String roomId) {
        GameState state = activeGames.get(roomId);
        if (state == null || !state.isGameActive()) return;

        int nextIdx = state.getCurrentQuestionIndex() + 1;
        if (nextIdx >= state.getQuestions().size()) {
            endGame(roomId);
            return;
        }

        state.clearRoundAnswers();
        state.setCurrentQuestionIndex(nextIdx);
        state.setQuestionStartTime(System.currentTimeMillis());
        state.setQuestionActive(true);

        Question q = state.getCurrentQuestion();
        QuestionDto dto = toDto(q, nextIdx + 1, Math.min(GameState.TOTAL_QUESTIONS, state.getQuestions().size()));
        broadcast(roomId, new GameEventDto(EventType.QUESTION, dto));

        log.debug("Room {} broadcasting question {}", roomId, nextIdx + 1);

        // Schedule bot answers
        List<BotPlayer> bots = roomBots.getOrDefault(roomId, List.of());
        for (BotPlayer bot : bots) {
            if (state.getEliminated().contains(bot.getUsername())) continue;
            int delay = bot.getAnswerDelayMs();
            String botAnswer = bot.decideAnswer(q.getCorrectOption());
            scheduler.schedule(() -> {
                GameState s = activeGames.get(roomId);
                if (s != null && s.isQuestionActive() && !s.getEliminated().contains(bot.getUsername())) {
                    s.getRoundAnswers().putIfAbsent(bot.getUsername(), botAnswer);
                }
            }, delay, TimeUnit.MILLISECONDS);
        }
    }

    /* ═══════════════════════════════════════════
       GAME OVER
       ═══════════════════════════════════════════ */

    private void endGame(String roomId) {
        GameState state = activeGames.remove(roomId);
        if (state == null) return;
        state.setGameActive(false);
        state.setQuestionActive(false);

        List<String> alive = state.getAlivePlayers();
        String winner = alive.size() == 1 ? alive.get(0) : null;

        // Build rankings by score (descending)
        List<Map<String, Object>> rankings = buildRankings(state);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("winner",   winner);
        payload.put("draw",     alive.size() != 1);
        payload.put("rankings", rankings);
        broadcast(roomId, new GameEventDto(EventType.GAME_OVER, payload));

        // Persist results async
        scheduler.execute(() -> persistMatch(roomId, state, winner, rankings));

        roomBots.remove(roomId);
        log.info("Game over in room {} — winner: {}", roomId, winner != null ? winner : "DRAW");
    }

    private List<Map<String, Object>> buildRankings(GameState state) {
        List<String> all = state.getAllPlayers();
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(state.getScores().entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());

        List<Map<String, Object>> rankings = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<String, Integer> e : sorted) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("rank",      rank++);
            r.put("username",  e.getKey());
            r.put("score",     e.getValue());
            r.put("isBot",     state.getBotUsernames().contains(e.getKey()));
            r.put("eliminated",state.getEliminated().contains(e.getKey()));
            rankings.add(r);
        }
        return rankings;
    }

    /* ═══════════════════════════════════════════
       PERSISTENCE
       ═══════════════════════════════════════════ */

    private void persistMatch(String roomId, GameState state, String winner,
                              List<Map<String, Object>> rankings) {
        try {
            MatchHistory match = new MatchHistory(roomId, LocalDateTime.now().minusSeconds(120));
            match.setEndTime(LocalDateTime.now());
            match.setWinnerUsername(winner);
            match.setTotalRounds(state.getCurrentQuestionIndex() + 1);
            matchHistoryRepo.save(match);

            for (Map<String, Object> r : rankings) {
                PlayerScore ps = new PlayerScore();
                ps.setUsername((String) r.get("username"));
                ps.setScore((Integer) r.get("score"));
                ps.setRank((Integer) r.get("rank"));
                ps.setEliminated((Boolean) r.get("eliminated"));
                ps.setBot((Boolean) r.get("isBot"));
                ps.setGuest(ps.getUsername().startsWith("guest_"));
                match.addScore(ps);
            }
            matchHistoryRepo.save(match);
        } catch (Exception e) {
            log.error("Failed to persist match for room {}: {}", roomId, e.getMessage());
        }
    }

    /* ═══════════════════════════════════════════
       HELPERS
       ═══════════════════════════════════════════ */

    private List<Question> fetchQuestions() {
        // 1. Try Gemini AI (primary source)
        try {
            List<Question> geminiQuestions = geminiService.generateDefaultQuestions();
            if (!geminiQuestions.isEmpty()) {
                log.info("Using {} AI-generated questions from Gemini", geminiQuestions.size());
                // Assign synthetic IDs so question matching works
                for (int i = 0; i < geminiQuestions.size(); i++) {
                    setTransientId(geminiQuestions.get(i), (long) -(i + 1));
                }
                Collections.shuffle(geminiQuestions);
                return geminiQuestions.subList(0, Math.min(GameState.TOTAL_QUESTIONS, geminiQuestions.size()));
            }
        } catch (Exception e) {
            log.warn("Gemini question fetch failed, falling back to DB: {}", e.getMessage());
        }

        // 2. Fallback: use static DB questions
        log.info("Falling back to database questions");
        List<Question> all = questionRepo.findAll();
        Collections.shuffle(all);
        return all.subList(0, Math.min(GameState.TOTAL_QUESTIONS, all.size()));
    }

    /** Reflectively set the @Id field on a transient Question so existing ID-based logic works. */
    private void setTransientId(Question q, long id) {
        try {
            var field = Question.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(q, id);
        } catch (Exception ignored) {
            // If reflection fails, the question just has a null ID — non-critical
        }
    }

    private QuestionDto toDto(Question q, int num, int total) {
        QuestionDto dto = new QuestionDto();
        dto.setId(q.getId());
        dto.setText(q.getText());
        dto.setOptions(Map.of(
                "A", q.getOptionA(),
                "B", q.getOptionB(),
                "C", q.getOptionC(),
                "D", q.getOptionD()
        ));
        dto.setCategory(q.getCategory());
        dto.setQuestionNumber(num);
        dto.setTotalQuestions(total);
        dto.setTimeLimitSeconds(GameState.QUESTION_TIME_MS / 1000);
        return dto;
    }

    private void broadcast(String roomId, GameEventDto event) {
        broker.convertAndSend("/topic/room/" + roomId, event);
    }
}
