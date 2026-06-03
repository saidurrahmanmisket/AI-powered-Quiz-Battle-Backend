package com.quizbattle.controller;

import com.quizbattle.entity.Question;
import com.quizbattle.service.GeminiQuestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API for Gemini AI question generation.
 * Used for testing/admin purposes and future category-specific room creation.
 */
@RestController
@RequestMapping("/api/ai")
public class GeminiController {

    private final GeminiQuestionService geminiService;

    public GeminiController(GeminiQuestionService geminiService) {
        this.geminiService = geminiService;
    }

    /**
     * Health check: confirms the Gemini integration is wired up.
     * GET /api/ai/status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> status() {
        return ResponseEntity.ok(Map.of(
                "status", "online",
                "provider", "Google Gemini 2.5 Flash",
                "mode", "ai-generated questions"
        ));
    }

    /**
     * Generate a preview set of questions (admin/debug only).
     * GET /api/ai/preview?category=Science&difficulty=MEDIUM&count=5
     */
    @GetMapping("/preview")
    public ResponseEntity<?> preview(
            @RequestParam(defaultValue = "General Knowledge") String category,
            @RequestParam(defaultValue = "MEDIUM") String difficulty,
            @RequestParam(defaultValue = "5") int count) {
        try {
            List<Question> questions = geminiService.generateQuestions(count, category, difficulty);
            if (questions.isEmpty()) {
                return ResponseEntity.status(503).body(Map.of(
                        "error", "Gemini API returned no questions. Check API key and network."
                ));
            }
            return ResponseEntity.ok(Map.of(
                    "count", questions.size(),
                    "category", category,
                    "difficulty", difficulty,
                    "questions", questions.stream().map(q -> Map.of(
                            "text", q.getText(),
                            "optionA", q.getOptionA(),
                            "optionB", q.getOptionB(),
                            "optionC", q.getOptionC(),
                            "optionD", q.getOptionD(),
                            "correctOption", q.getCorrectOption(),
                            "category", q.getCategory(),
                            "difficulty", q.getDifficulty()
                    )).toList()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}
