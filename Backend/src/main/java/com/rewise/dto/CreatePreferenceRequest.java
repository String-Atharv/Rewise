package com.rewise.dto;

import com.rewise.model.enums.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePreferenceRequest {

    @NotBlank(message = "Topic name is required")
    private String topicName;

    @NotNull(message = "Difficulty is required")
    private Difficulty difficulty;

    private LocalTime preferredTime;

    @jakarta.validation.constraints.Min(value = 1, message = "Duration must be at least 1 day")
    private int durationDays;
}
