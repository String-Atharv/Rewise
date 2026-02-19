package com.rewise.repository;

import com.rewise.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByTopicId(Long topicId);

    List<Question> findByConceptId(Long conceptId);

    // Find questions the user has NOT seen yet for a given concept
    @Query("SELECT q FROM Question q WHERE q.concept.id = :conceptId " +
            "AND q.id NOT IN (SELECT s.question.id FROM UserQuestionStats s WHERE s.user.id = :userId)")
    List<Question> findUnseenByConceptAndUser(@Param("conceptId") Long conceptId, @Param("userId") Long userId);
}
