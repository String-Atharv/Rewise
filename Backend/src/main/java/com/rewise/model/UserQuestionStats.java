package com.rewise.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_question_stats", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "user_id", "question_id" })
})
public class UserQuestionStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Builder.Default
    private int timesSeen = 0;

    @Builder.Default
    private int timesCorrect = 0;

    @Builder.Default
    private int timesWrong = 0;

    private LocalDate lastSeenDate;

    @Builder.Default
    private int retentionIntervalDays = 0;

    private LocalDate nextEligibleDate;

    @Builder.Default
    private double wrongPriorityScore = 0;
}
