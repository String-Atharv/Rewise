package com.rewise.dto;

import com.rewise.model.enums.QuizStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizDto {
    private Long id;
    private String topicName;
    private QuizStatus status;
    private int score;
    private int totalQuestions;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private List<QuestionDto> questions;
}
