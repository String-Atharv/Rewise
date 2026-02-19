package com.rewise.repository;

import com.rewise.model.UserQuestionStats;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UserQuestionStatsRepository extends JpaRepository<UserQuestionStats, Long> {

    Optional<UserQuestionStats> findByUserIdAndQuestionId(Long userId, Long questionId);

    // Wrong reinforcement: timesWrong > timesCorrect AND eligible today
    @Query("SELECT s FROM UserQuestionStats s WHERE s.user.id = :userId " +
            "AND s.timesWrong > s.timesCorrect " +
            "AND s.nextEligibleDate <= :today " +
            "ORDER BY s.wrongPriorityScore DESC")
    List<UserQuestionStats> findWrongReinforcement(@Param("userId") Long userId,
            @Param("today") LocalDate today,
            Pageable pageable);

    // Retention: timesCorrect > 0, not in wrong category, eligible today
    @Query("SELECT s FROM UserQuestionStats s WHERE s.user.id = :userId " +
            "AND s.timesCorrect > 0 " +
            "AND s.timesWrong <= s.timesCorrect " +
            "AND s.nextEligibleDate <= :today " +
            "ORDER BY s.nextEligibleDate ASC")
    List<UserQuestionStats> findRetention(@Param("userId") Long userId,
            @Param("today") LocalDate today,
            Pageable pageable);

    // Count how many questions a user has seen for a given concept
    @Query("SELECT COUNT(s) FROM UserQuestionStats s WHERE s.user.id = :userId " +
            "AND s.question.concept.id = :conceptId")
    long countByUserIdAndConceptId(@Param("userId") Long userId, @Param("conceptId") Long conceptId);
}
