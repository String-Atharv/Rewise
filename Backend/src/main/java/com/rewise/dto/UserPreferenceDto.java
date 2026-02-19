package com.rewise.dto;

import com.rewise.model.enums.Difficulty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPreferenceDto {
    private Long id;
    private Long topicId;
    private String topicName;
    private Difficulty difficulty;
    private LocalTime preferredTime;
    private int durationDays;
    private java.time.LocalDate startDate;
    private boolean active;
}
