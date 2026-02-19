package com.rewise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAttemptDto {
    private Long questionId;
    private String questionText;
    private String selectedOption;
    private String correctOption;
    private boolean correct;
    private String explanation;
}
