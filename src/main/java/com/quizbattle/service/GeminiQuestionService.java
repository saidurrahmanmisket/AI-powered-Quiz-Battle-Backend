package com.quizbattle.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizbattle.entity.Question;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Generates trivia questions dynamically using the Google Gemini API.
 * Falls back to an empty list on any error so the caller can use DB questions instead.
 */
@Service
public class GeminiQuestionService {

    private static final Logger log = LoggerFactory.getLogger(GeminiQuestionService.class);

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    @Value("${gemini.questions.count:10}")
    private int questionCount;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** Categories to randomly pick from for variety */
    private static final List<String> CATEGORIES = List.of(
            "General Knowledge", "Science", "History", "Geography",
            "Technology", "Sports", "Movies", "Music", "Literature", "Mathematics"
    );

    private static final List<String> DIFFICULTIES = List.of("EASY", "MEDIUM", "HARD");

    /**
     * Generates {@code count} unique trivia questions via Gemini.
     * Returns an empty list if the API call fails.
     */
    public List<Question> generateQuestions(int count, String category, String difficulty) {
        String prompt = buildPrompt(count, category, difficulty);
        String raw = callGeminiApi(prompt);
        if (raw == null) return Collections.emptyList();
        return parseQuestions(raw);
    }

    /** Generates a default set using a random category and mixed difficulty. */
    public List<Question> generateDefaultQuestions() {
        String category = CATEGORIES.get(new Random().nextInt(CATEGORIES.size()));
        return generateQuestions(questionCount, category, "MIXED");
    }

    /* ─── PROMPT BUILDER ────────────────────────────────────────────── */

    private String buildPrompt(int count, String category, String difficulty) {
        return String.format("""
                Generate exactly %d trivia quiz questions about "%s" with difficulty "%s".

                Rules:
                - Each question must have exactly 4 answer options (A, B, C, D).
                - Only one option is correct.
                - The correct answer must genuinely be the right answer.
                - Questions must be engaging, clear, and factually accurate.
                - Avoid repetitive or trivial questions.
                - Do NOT include "Question N:" prefixes; just output raw JSON.

                Respond ONLY with a valid JSON array (no markdown, no code fences) in this exact format:
                [
                  {
                    "text": "Question text here?",
                    "optionA": "First option",
                    "optionB": "Second option",
                    "optionC": "Third option",
                    "optionD": "Fourth option",
                    "correctOption": "A",
                    "category": "%s",
                    "difficulty": "%s"
                  }
                ]
                """,
                count, category, difficulty, category,
                difficulty.equals("MIXED") ? "MEDIUM" : difficulty
        );
    }

    /* ─── GEMINI REST CALL ───────────────────────────────────────────── */

    private String callGeminiApi(String prompt) {
        try {
            String url = apiUrl + "?key=" + apiKey;

            Map<String, Object> part = Map.of("text", prompt);
            Map<String, Object> content = Map.of("parts", List.of(part));
            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(content),
                    "generationConfig", Map.of(
                            "temperature", 0.7,
                            "maxOutputTokens", 4096,
                            "topP", 0.95
                    )
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return extractTextFromResponse(response.getBody());
            }
            log.warn("Gemini API returned status: {}", response.getStatusCode());
        } catch (Exception e) {
            log.error("Gemini API call failed: {}", e.getMessage());
        }
        return null;
    }

    private String extractTextFromResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode text = root
                    .path("candidates").get(0)
                    .path("content")
                    .path("parts").get(0)
                    .path("text");
            return text.asText();
        } catch (Exception e) {
            log.error("Failed to extract text from Gemini response: {}", e.getMessage());
            return null;
        }
    }

    /* ─── PARSER ─────────────────────────────────────────────────────── */

    private List<Question> parseQuestions(String raw) {
        List<Question> questions = new ArrayList<>();
        try {
            // Strip markdown code fences if Gemini wrapped anyway
            String json = raw.trim();
            if (json.startsWith("```")) {
                int start = json.indexOf('[');
                int end   = json.lastIndexOf(']');
                if (start != -1 && end != -1) {
                    json = json.substring(start, end + 1);
                }
            }

            JsonNode arr = objectMapper.readTree(json);
            if (!arr.isArray()) {
                log.warn("Gemini response is not a JSON array");
                return questions;
            }

            for (JsonNode node : arr) {
                try {
                    String text    = node.path("text").asText();
                    String a       = node.path("optionA").asText();
                    String b       = node.path("optionB").asText();
                    String c       = node.path("optionC").asText();
                    String d       = node.path("optionD").asText();
                    String correct = node.path("correctOption").asText().toUpperCase().trim();
                    String cat     = node.path("category").asText("General Knowledge");
                    String diff    = node.path("difficulty").asText("MEDIUM");

                    // Validate
                    if (text.isBlank() || a.isBlank() || b.isBlank() || c.isBlank() || d.isBlank()) continue;
                    if (!List.of("A", "B", "C", "D").contains(correct)) continue;

                    // Use transient Question (not persisted – Gemini questions are ephemeral)
                    Question q = new Question(text, a, b, c, d, correct, cat, diff);
                    questions.add(q);
                } catch (Exception e) {
                    log.warn("Skipping malformed question node: {}", e.getMessage());
                }
            }

            log.info("Parsed {} questions from Gemini response", questions.size());
        } catch (Exception e) {
            log.error("Failed to parse Gemini questions: {}", e.getMessage());
        }
        return questions;
    }
}
