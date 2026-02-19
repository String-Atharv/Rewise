package com.rewise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizResultDto {
    private Long quizId;
    private String topicName;
    private int score;
    private int totalQuestions;
    private List<UserAttemptDto> attempts;
    private StreakDto streak;
}
