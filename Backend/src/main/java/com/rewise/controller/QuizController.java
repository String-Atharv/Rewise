package com.rewise.controller;

import com.rewise.dto.QuizDto;
import com.rewise.dto.QuizResultDto;
import com.rewise.dto.QuizSubmitRequest;
import com.rewise.dto.StreakDto;
import com.rewise.model.User;
import com.rewise.service.DailyQuizService;
import com.rewise.service.QuizService;
import com.rewise.service.StreakService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;
    private final DailyQuizService dailyQuizService;
    private final StreakService streakService;

    @PostMapping("/quiz/daily")
    public ResponseEntity<QuizDto> generateDailyQuiz(@AuthenticationPrincipal User user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(dailyQuizService.generateDailyQuiz(user.getId()));
    }

    @PostMapping("/quiz/{id}/submit")
    public ResponseEntity<QuizResultDto> submitQuiz(
            @AuthenticationPrincipal User user,
            @PathVariable Long id,
            @Valid @RequestBody QuizSubmitRequest request) {
        return ResponseEntity.ok(quizService.submitQuiz(user.getId(), id, request));
    }

    @GetMapping("/quiz/{id}")
    public ResponseEntity<QuizDto> getQuiz(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        return ResponseEntity.ok(quizService.getQuizById(user.getId(), id));
    }

    @GetMapping("/quiz")
    public ResponseEntity<List<QuizDto>> getMyQuizzes(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(quizService.getUserQuizzes(user.getId()));
    }

    @GetMapping("/streak")
    public ResponseEntity<StreakDto> getMyStreak(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(streakService.getStreak(user.getId()));
    }
}
