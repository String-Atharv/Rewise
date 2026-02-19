package com.rewise.repository;

import com.rewise.model.Quiz;
import com.rewise.model.enums.QuizStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByUserId(Long userId);

    List<Quiz> findByUserIdAndStatus(Long userId, QuizStatus status);

    List<Quiz> findByUserIdAndTopicId(Long userId, Long topicId);

    java.util.Optional<Quiz> findTopByUserIdAndCreatedAtBetween(Long userId, java.time.LocalDateTime start,
            java.time.LocalDateTime end);
}
