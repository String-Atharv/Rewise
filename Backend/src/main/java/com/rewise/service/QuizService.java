package com.rewise.service;

import com.rewise.dto.*;
import com.rewise.exception.BadRequestException;
import com.rewise.exception.ResourceNotFoundException;
import com.rewise.model.*;
import com.rewise.model.enums.QuizStatus;
import com.rewise.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class QuizService {

        private final QuizRepository quizRepository;
        private final UserAttemptRepository attemptRepository;
        private final UserQuestionStatsRepository statsRepository;
        private final StreakService streakService;

        @Transactional
        public QuizResultDto submitQuiz(Long userId, Long quizId, QuizSubmitRequest request) {
                Quiz quiz = quizRepository.findById(quizId)
                                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));

                if (!quiz.getUser().getId().equals(userId)) {
                        throw new BadRequestException("This quiz does not belong to you");
                }

                if (quiz.getStatus() == QuizStatus.COMPLETED) {
                        throw new BadRequestException("This quiz has already been submitted");
                }

                Map<Long, Question> questionMap = quiz.getQuestions().stream()
                                .collect(Collectors.toMap(Question::getId, q -> q));

                int score = 0;
                List<UserAttempt> attempts = new ArrayList<>();
                List<UserAttemptDto> attemptDtos = new ArrayList<>();
                LocalDate today = LocalDate.now();

                for (AnswerDto answer : request.getAnswers()) {
                        Question question = questionMap.get(answer.getQuestionId());
                        if (question == null) {
                                throw new BadRequestException(
                                                "Question with id " + answer.getQuestionId()
                                                                + " is not part of this quiz");
                        }

                        boolean isCorrect = question.getCorrectOption().equalsIgnoreCase(answer.getSelectedOption());
                        if (isCorrect)
                                score++;

                        UserAttempt attempt = UserAttempt.builder()
                                        .quiz(quiz)
                                        .question(question)
                                        .selectedOption(answer.getSelectedOption())
                                        .correct(isCorrect)
                                        .build();
                        attempts.add(attempt);

                        attemptDtos.add(UserAttemptDto.builder()
                                        .questionId(question.getId())
                                        .questionText(question.getQuestionText())
                                        .selectedOption(answer.getSelectedOption())
                                        .correctOption(question.getCorrectOption())
                                        .correct(isCorrect)
                                        .explanation(question.getExplanation())
                                        .build());

                        // ─── Update UserQuestionStats ───
                        updateQuestionStats(userId, question, isCorrect, today);
                }

                attemptRepository.saveAll(attempts);

                quiz.setScore(score);
                quiz.setStatus(QuizStatus.COMPLETED);
                quiz.setCompletedAt(LocalDateTime.now());
                quizRepository.save(quiz);

                StreakDto streakDto = streakService.updateStreak(userId);

                return QuizResultDto.builder()
                                .quizId(quiz.getId())
                                .topicName(quiz.getTopic() != null ? quiz.getTopic().getName() : "Daily Mix")
                                .score(score)
                                .totalQuestions(quiz.getTotalQuestions())
                                .attempts(attemptDtos)
                                .streak(streakDto)
                                .build();
        }

        private void updateQuestionStats(Long userId, Question question, boolean isCorrect, LocalDate today) {
                // If this is a reframed question, update the ORIGINAL question's stats
                Long originalQuestionId = question.getReframedFromId();
                if (originalQuestionId != null) {
                        updateOriginalStats(userId, originalQuestionId, isCorrect, today);
                }

                // Also update stats for the answered question itself
                UserQuestionStats stats = statsRepository.findByUserIdAndQuestionId(userId, question.getId())
                                .orElse(null);

                if (stats == null) {
                        log.debug("No stats found for user {} question {}, skipping", userId, question.getId());
                        return;
                }

                applyStatsUpdate(stats, isCorrect, today);
                statsRepository.save(stats);
        }

        private void updateOriginalStats(Long userId, Long originalQuestionId, boolean isCorrect, LocalDate today) {
                UserQuestionStats originalStats = statsRepository.findByUserIdAndQuestionId(userId, originalQuestionId)
                                .orElse(null);
                if (originalStats == null) {
                        log.debug("No stats for original Q#{}, skipping", originalQuestionId);
                        return;
                }

                applyStatsUpdate(originalStats, isCorrect, today);
                statsRepository.save(originalStats);
                log.info("Updated original Q#{} stats via reframed answer: correct={}", originalQuestionId, isCorrect);
        }

        private void applyStatsUpdate(UserQuestionStats stats, boolean isCorrect, LocalDate today) {
                stats.setTimesSeen(stats.getTimesSeen() + 1);
                stats.setLastSeenDate(today);

                if (isCorrect) {
                        stats.setTimesCorrect(stats.getTimesCorrect() + 1);

                        // Retention logic: spaced repetition
                        if (stats.getRetentionIntervalDays() == 0) {
                                stats.setRetentionIntervalDays(2);
                        } else {
                                stats.setRetentionIntervalDays(stats.getRetentionIntervalDays() * 2);
                        }
                        stats.setNextEligibleDate(today.plusDays(stats.getRetentionIntervalDays()));

                        // Decrease wrong priority significantly on correct answer
                        stats.setWrongPriorityScore(Math.max(0, stats.getWrongPriorityScore() - 10));

                } else {
                        stats.setTimesWrong(stats.getTimesWrong() + 1);

                        // Wrong reinforcement: come back tomorrow
                        stats.setNextEligibleDate(today.plusDays(1));

                        // Recalculate wrong priority score
                        long daysSinceLastSeen = stats.getLastSeenDate() != null
                                        ? ChronoUnit.DAYS.between(stats.getLastSeenDate(), today)
                                        : 0;
                        stats.setWrongPriorityScore((stats.getTimesWrong() * 5.0) - daysSinceLastSeen);
                }
        }

        public QuizDto getQuizById(Long userId, Long quizId) {
                Quiz quiz = quizRepository.findById(quizId)
                                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));

                if (!quiz.getUser().getId().equals(userId)) {
                        throw new BadRequestException("This quiz does not belong to you");
                }

                boolean hideAnswers = quiz.getStatus() == QuizStatus.PENDING;
                return toQuizDto(quiz, hideAnswers);
        }

        public List<QuizDto> getUserQuizzes(Long userId) {
                return quizRepository.findByUserId(userId).stream()
                                .map(q -> toQuizDto(q, false))
                                .toList();
        }

        private QuizDto toQuizDto(Quiz quiz, boolean hideAnswers) {
                List<QuestionDto> questionDtos = quiz.getQuestions().stream()
                                .map(q -> QuestionDto.builder()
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
