package com.rewise.repository;

import com.rewise.model.UserAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserAttemptRepository extends JpaRepository<UserAttempt, Long> {
    List<UserAttempt> findByQuizId(Long quizId);
}
