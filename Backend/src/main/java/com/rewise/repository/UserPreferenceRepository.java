package com.rewise.repository;

import com.rewise.model.UserPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface UserPreferenceRepository extends JpaRepository<UserPreference, Long> {
    List<UserPreference> findByUserId(Long userId);

    Optional<UserPreference> findByUserIdAndTopicId(Long userId, Long topicId);

    boolean existsByUserIdAndTopicId(Long userId, Long topicId);

    List<UserPreference> findByUserIdAndActiveTrue(Long userId);

    @Query("SELECT p FROM UserPreference p JOIN FETCH p.user JOIN FETCH p.topic WHERE p.preferredTime = :time AND p.active = true")
    List<UserPreference> findByPreferredTimeAndActiveTrue(@Param("time") LocalTime time);
}
