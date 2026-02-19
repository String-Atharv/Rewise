package com.rewise.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rewise.model.Concept;
import com.rewise.model.Question;
import com.rewise.model.Topic;
import com.rewise.model.enums.Difficulty;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class GeminiService {

    @Value("${GEMINI_API_KEY:}")
    private String apiKey;

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    public List<Question> generateQuestions(Topic topic, Concept concept, Difficulty difficulty, int count) {
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("YOUR_API_KEY_HERE")) {
            log.warn("Gemini API Key is missing or invalid. Skipping AI generation.");
            return Collections.emptyList();
        }

        String conceptClause = concept != null
                ? String.format(" focusing on the concept '%s'", concept.getName())
                : "";

        String prompt = String.format("""
                Generate %d tricky, application-based MCQs on "%s"%s at "%s" level.

                Requirements:
                - Test deep understanding, not definitions.
                - Target common misconceptions.
                - Include close distractors.
                - Provide clear explanation of why correct option is right

                Return ONLY a valid raw JSON array (no markdown) with fields:
                questionText, optionA, optionB, optionC, optionD, correctOption (A/B/C/D), explanation.
                """, count, topic.getName(), conceptClause, difficulty);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)))));

        try {
            String response = webClientBuilder.build()
                    .post()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("generativelanguage.googleapis.com")
                            .path("/v1beta/models/gemini-2.5-flash:generateContent")
                            .queryParam("key", apiKey)
                            .build())
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return parseGeminiResponse(response, topic, concept);

        } catch (Exception e) {
            log.error("Error calling Gemini API: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Generates a reframed version of an existing question.
     * Same concept, different wording, different options.
     */
    public Question reframeQuestion(Question original, Difficulty difficulty) {
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("YOUR_API_KEY_HERE")) {
            return null;
        }

        String conceptName = original.getConcept() != null ? original.getConcept().getName() : "General";
        String topicName = original.getTopic().getName();

        String prompt = String.format(
                """
                        Existing question on "%s" – concept "%s":

                        "%s"
                        Options:
                        A) %s
                        B) %s
                        C) %s
                        D) %s
                        Correct: %s

                        Generate ONE new MCQ testing the SAME concept but using a completely different scenario, wording, and options. Do not paraphrase. Make it tricky and misconception-focused. Difficulty: %s.

                        Return ONLY a valid raw JSON object (no markdown) with:
                        questionText, optionA, optionB, optionC, optionD, correctOption (A/B/C/D), explanation.
                        """,
                topicName, conceptName, original.getQuestionText(),
                original.getOptionA(), original.getOptionB(),
                original.getOptionC(), original.getOptionD(),
                original.getCorrectOption(), difficulty);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)))));

        try {
            String response = webClientBuilder.build()
                    .post()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("generativelanguage.googleapis.com")
                            .path("/v1beta/models/gemini-2.5-flash:generateContent")
                            .queryParam("key", apiKey)
                            .build())
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            List<Question> parsed = parseGeminiResponse(response, original.getTopic(), original.getConcept());
            if (!parsed.isEmpty()) {
                Question reframed = parsed.get(0);
                reframed.setReframedFromId(original.getId());
                return reframed;
            }
        } catch (Exception e) {
            log.error("Error reframing question via Gemini: {}", e.getMessage());
        }
        return null;
    }

    public List<String> generateConcepts(String topicName, int durationDays, String difficulty) {
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("YOUR_API_KEY_HERE")) {
            log.warn("Gemini API Key is missing or placeholder. Cannot generate concepts.");
            return Collections.emptyList();
        }

        log.info("Generating concepts — topic: '{}', days: {}, difficulty: {}, keyPrefix: {}...",
                topicName, durationDays, difficulty, apiKey.substring(0, Math.min(8, apiKey.length())));

        int conceptCount;
        String priorityHint;
        if (durationDays <= 7) {
            conceptCount = 8;
            priorityHint = "Only include the most critical, high-impact concepts that are absolutely essential. Focus on fundamentals that will give the biggest learning ROI in a short time.";
        } else if (durationDays <= 21) {
            conceptCount = 15;
            priorityHint = "Include core fundamentals and important intermediate concepts.";
        } else if (durationDays <= 60) {
            conceptCount = 20;
            priorityHint = "Cover the topic comprehensively including advanced concepts.";
        } else {
            conceptCount = 25;
            priorityHint = "Cover the topic deeply including advanced, niche, and real-world application concepts.";
        }

        String difficultyHint;
        if ("EASY".equalsIgnoreCase(difficulty)) {
            difficultyHint = "Target a BEGINNER audience. Focus on foundational, introductory concepts that someone new to this field must learn first. Avoid advanced or niche topics.";
        } else if ("HARD".equalsIgnoreCase(difficulty)) {
            difficultyHint = "Target an ADVANCED audience. Focus on complex, nuanced, and expert-level concepts including edge cases, performance optimizations, design patterns, and real-world challenges. Skip basic/introductory topics.";
        } else {
            difficultyHint = "Target an INTERMEDIATE audience. Balance foundational knowledge with practical, moderately complex concepts.";
        }

        String prompt = String.format(
                """
                        Generate exactly %d modern, essential concepts for the topic "%s" that a student should master.

                        Difficulty level: %s
                        %s

                        Duration context: The student has %d days to study.
                        %s

                        Requirements:
                        - Each concept should be specific and actionable (not vague categories)
                        - Keep concept titles CONCISE (under 15 words) — avoid lengthy descriptions
                        - Order them by priority — most essential concepts first
                        - Tailor complexity to the difficulty level

                        Return ONLY a valid raw JSON array of strings (no markdown, no code blocks, no explanation).
                        Example: ["Concept A", "Concept B", "Concept C"]
                        """,
                conceptCount, topicName, difficulty, difficultyHint, durationDays, priorityHint);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)))));

        try {
            log.info("Calling Gemini API for {} concepts...", conceptCount);
            String response = webClientBuilder.build()
                    .post()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("generativelanguage.googleapis.com")
                            .path("/v1beta/models/gemini-2.5-flash:generateContent")
                            .queryParam("key", apiKey)
                            .build())
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            log.info("Gemini API responded, parsing concepts...");
            List<String> concepts = parseConceptsResponse(response);
            log.info("Parsed {} concepts from Gemini response", concepts.size());
            return concepts;

        } catch (Exception e) {
            log.error("Error generating concepts via Gemini: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    private List<String> parseConceptsResponse(String responseBody) {
        try {
            JsonNode rootNode = objectMapper.readTree(responseBody);
            JsonNode candidates = rootNode.path("candidates");
            if (candidates.isMissingNode() || candidates.isEmpty()) {
                return Collections.emptyList();
            }

            String jsonText = candidates.get(0).path("content").path("parts").get(0).path("text").asText();
            jsonText = jsonText.replace("```json", "").replace("```", "").trim();

            return objectMapper.readValue(jsonText, new TypeReference<>() {
            });
        } catch (Exception e) {
            log.error("Failed to parse concepts JSON: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<Question> parseGeminiResponse(String responseBody, Topic topic, Concept concept) {
        try {
            JsonNode rootNode = objectMapper.readTree(responseBody);
            JsonNode candidates = rootNode.path("candidates");
            if (candidates.isMissingNode() || candidates.isEmpty()) {
                log.warn("Gemini returned no candidates.");
                return Collections.emptyList();
            }

            JsonNode content = candidates.get(0).path("content");
            JsonNode parts = content.path("parts");
            if (parts.isMissingNode() || parts.isEmpty()) {
                log.warn("Gemini returned no content parts.");
                return Collections.emptyList();
            }

            String jsonText = parts.get(0).path("text").asText();
            jsonText = jsonText.replace("```json", "").replace("```", "").trim();

            List<Map<String, String>> questionsData = objectMapper.readValue(jsonText, new TypeReference<>() {
            });

            return questionsData.stream()
                    .map(data -> Question.builder()
                            .topic(topic)
                            .concept(concept)
                            .questionText(data.get("questionText"))
                            .optionA(data.get("optionA"))
                            .optionB(data.get("optionB"))
                            .optionC(data.get("optionC"))
                            .optionD(data.get("optionD"))
                            .correctOption(data.get("correctOption"))
                            .explanation(data.get("explanation"))
                            .aiGenerated(true)
                            .build())
                    .collect(Collectors.toList());

        } catch (JsonProcessingException e) {
            log.error("Failed to parse Gemini JSON response: {}", e.getMessage());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("Unexpected error parsing Gemini response: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
