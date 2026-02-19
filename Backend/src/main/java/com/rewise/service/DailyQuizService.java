package com.rewise.service;

import com.rewise.dto.QuizDto;
import com.rewise.exception.BadRequestException;
import com.rewise.exception.ResourceNotFoundException;
import com.rewise.model.*;
import com.rewise.model.enums.Difficulty;
import com.rewise.model.enums.QuizStatus;
import com.rewise.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class DailyQuizService {

    private final UserRepository userRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final ConceptRepository conceptRepository;
    private final QuestionRepository questionRepository;
    private final UserQuestionStatsRepository statsRepository;
    private final QuizRepository quizRepository;
    private final GeminiService geminiService;

    @Transactional
    public QuizDto generateDailyQuiz(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        LocalDate today = LocalDate.now();

        // Check if quiz already exists for today
        Optional<Quiz> existingQuiz = quizRepository.findTopByUserIdAndCreatedAtBetween(
                userId, today.atStartOfDay(), today.atTime(java.time.LocalTime.MAX));

        if (existingQuiz.isPresent()) {
            log.info("Returning existing daily quiz #{} for user {}", existingQuiz.get().getId(), userId);
            return toQuizDto(existingQuiz.get());
        }

        List<Question> quizQuestions = new ArrayList<>();

        // Get active preference to determine study plan
        UserPreference preference = userPreferenceRepository.findByUserIdAndActiveTrue(userId).stream()
                .findFirst()
                .orElse(null);

        if (preference == null) {
            throw new BadRequestException("Please set a study plan (Topic & Duration) first.");
        }

        Difficulty difficulty = preference.getDifficulty();

        // ─── STAGE 1: Reframed Review (Wrong + Retention) ───
        // Target: 4 questions total for review
        List<UserQuestionStats> wrongStats = statsRepository.findWrongReinforcement(
                userId, today, PageRequest.of(0, 2));
        List<Question> wrongReframed = reframeQuestions(wrongStats, difficulty);
        quizQuestions.addAll(wrongReframed);

        int retentionNeeded = 4 - quizQuestions.size();
        List<UserQuestionStats> retentionStats = statsRepository.findRetention(
                userId, today, PageRequest.of(0, retentionNeeded));
        List<Question> retentionReframed = reframeQuestions(retentionStats, difficulty);
        quizQuestions.addAll(retentionReframed);

        log.info("Review section: {} questions ({} wrong, {} retention)",
                quizQuestions.size(), wrongReframed.size(), retentionReframed.size());

        // ─── STAGE 2: New Concept Learning ───
        // Target: Fill remaining slots (usually 4) with NEW questions from today's
        // syllabus
        int newQuestionsNeeded = 8 - quizQuestions.size();
        if (newQuestionsNeeded > 0) {
            List<Question> newQuestions = generateScheduledNewQuestions(user, preference, newQuestionsNeeded);
            quizQuestions.addAll(newQuestions);
        }

        if (quizQuestions.isEmpty()) {
            throw new BadRequestException("Could not generate any questions. Syllabus might be complete or empty.");
        }

        // Shuffle & Save
        Collections.shuffle(quizQuestions);

        Quiz quiz = Quiz.builder()
                .user(user)
                .topic(preference.getTopic())
                .status(QuizStatus.PENDING)
                .totalQuestions(quizQuestions.size())
                .questions(new ArrayList<>(quizQuestions))
                .score(0)
                .attempts(new ArrayList<>())
                .build();

        quiz = quizRepository.save(quiz);
        log.info("Daily Quiz #{} generated. Day {}/{} of plan.", quiz.getId(),
                java.time.temporal.ChronoUnit.DAYS.between(preference.getStartDate(), today) + 1,
                preference.getDurationDays());

        return toQuizDto(quiz);
    }

    /**
     * Takes original wrong/retention questions and generates reframed versions via
     * Gemini.
     * Each reframed question has reframedFromId pointing to the original.
     */
    private List<Question> reframeQuestions(List<UserQuestionStats> stats, Difficulty difficulty) {
        List<Question> reframed = new ArrayList<>();

        for (UserQuestionStats stat : stats) {
            Question original = stat.getQuestion();
            Question reframedQ = geminiService.reframeQuestion(original, difficulty);

            if (reframedQ != null) {
                reframedQ = questionRepository.save(reframedQ);
                reframed.add(reframedQ);
                log.debug("Reframed Q#{} -> Q#{} (concept: {})",
                        original.getId(), reframedQ.getId(),
                        original.getConcept() != null ? original.getConcept().getName() : "N/A");
            } else {
                // Fallback: use original if reframing fails
                log.warn("Failed to reframe Q#{}, using original", original.getId());
                reframed.add(original);
            }
        }

        return reframed;
    }

    private List<Question> generateScheduledNewQuestions(User user, UserPreference pref, int count) {
        List<Concept> allConcepts = conceptRepository.findByTopicId(pref.getTopic().getId());

        if (allConcepts.isEmpty()) {
            // Edge case: No concepts (shouldn't happen if Gemini worked)
            return Collections.emptyList();
        }

        // Calculate Schedule
        long dayNumber = java.time.temporal.ChronoUnit.DAYS.between(pref.getStartDate(), LocalDate.now()) + 1;

        // Circular logic if user exceeds duration (review mode)
        if (dayNumber > pref.getDurationDays()) {
            log.info("User exceeded plan duration. Mixing concepts randomly.");
            // Just return random concepts
            Collections.shuffle(allConcepts);
            return generateForConcepts(user, pref, allConcepts.subList(0, Math.min(count, allConcepts.size())), count);
        }

        // Determine Today's Chunk
        double chunkSize = (double) allConcepts.size() / pref.getDurationDays();
        int startIndex = (int) ((dayNumber - 1) * chunkSize);
        int endIndex = (int) (dayNumber * chunkSize);

        // Ensure at least 1 concept if chunk < 1 (short topic, long duration)
        if (startIndex == endIndex && startIndex < allConcepts.size()) {
            endIndex = startIndex + 1;
        }

        // Bound checks
        endIndex = Math.min(endIndex, allConcepts.size());
        if (startIndex >= allConcepts.size()) {
            startIndex = 0; // wrap around or just take last
            endIndex = Math.min(count, allConcepts.size());
        }

        List<Concept> todaysConcepts = allConcepts.subList(startIndex, endIndex);
        log.info("Day {} Study Plan: Covering concepts {} to {} of {}", dayNumber, startIndex, endIndex,
                allConcepts.size());

        return generateForConcepts(user, pref, todaysConcepts, count);
    }

    private List<Question> generateForConcepts(User user, UserPreference pref, List<Concept> concepts, int totalCount) {
        List<Question> result = new ArrayList<>();
        if (concepts.isEmpty())
            return result;

        int questionsPerConcept = (int) Math.ceil((double) totalCount / concepts.size());

        for (Concept concept : concepts) {
            if (result.size() >= totalCount)
                break;

            // 1. Try DB first
            List<Question> unseen = questionRepository.findUnseenByConceptAndUser(concept.getId(), user.getId());
            if (!unseen.isEmpty()) {
                result.add(unseen.get(0)); // Take 1
                continue;
            }

            // 2. Generate via Gemini
            List<Question> generated = geminiService.generateQuestions(
                    pref.getTopic(), concept, pref.getDifficulty(), questionsPerConcept);

            if (!generated.isEmpty()) {
                questionRepository.saveAll(generated);
                result.addAll(generated);
            }
        }

        // If still short, backfill from same concepts
        while (result.size() < totalCount) {
            // ... fill logic or break
            break; // simplified for now
        }

        return result;
    }

    private QuizDto toQuizDto(Quiz quiz) {
        List<com.rewise.dto.QuestionDto> questionDtos = quiz.getQuestions().stream()
                .map(q -> com.rewise.dto.QuestionDto.builder()
                        .id(q.getId())
                        .questionText(q.getQuestionText())
                        .optionA(q.getOptionA())
                        .optionB(q.getOptionB())
                        .optionC(q.getOptionC())
                        .optionD(q.getOptionD())
                        .build())
                .toList();

        return QuizDto.builder()
                .id(quiz.getId())
                .topicName(quiz.getTopic() != null ? quiz.getTopic().getName() : "Daily Mix")
                .status(quiz.getStatus())
                .score(quiz.getScore())
                .totalQuestions(quiz.getTotalQuestions())
                .createdAt(quiz.getCreatedAt())
                .completedAt(quiz.getCompletedAt())
                .questions(questionDtos)
                .build();
    }
}
