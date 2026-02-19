package com.rewise.service;

import com.rewise.dto.StreakDto;
import com.rewise.model.Streak;
import com.rewise.model.User;
import com.rewise.repository.StreakRepository;
import com.rewise.repository.UserRepository;
import com.rewise.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@SuppressWarnings("null")
public class StreakService {

    private final StreakRepository streakRepository;
    private final UserRepository userRepository;

    @Transactional
    public StreakDto updateStreak(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Streak streak = streakRepository.findByUserId(userId)
                .orElseGet(() -> streakRepository.save(
                        Streak.builder().user(user).currentStreak(0).longestStreak(0).build()));

        LocalDate today = LocalDate.now();
        LocalDate lastActivity = streak.getLastActivityDate();

        if (lastActivity == null || lastActivity.isBefore(today.minusDays(1))) {
            // Streak broken or first activity — reset to 1
            streak.setCurrentStreak(1);
        } else if (lastActivity.equals(today.minusDays(1))) {
            // Consecutive day — increment
            streak.setCurrentStreak(streak.getCurrentStreak() + 1);
        }
        // If lastActivity is today, don't change (already counted)

        if (streak.getCurrentStreak() > streak.getLongestStreak()) {
            streak.setLongestStreak(streak.getCurrentStreak());
        }

        streak.setLastActivityDate(today);
        streakRepository.save(streak);

        return toDto(streak);
    }

    public StreakDto getStreak(Long userId) {
        Streak streak = streakRepository.findByUserId(userId)
                .orElse(Streak.builder().currentStreak(0).longestStreak(0).build());
        return toDto(streak);
    }

    private StreakDto toDto(Streak streak) {
        return StreakDto.builder()
                .currentStreak(streak.getCurrentStreak())
                .longestStreak(streak.getLongestStreak())
                .lastActivityDate(streak.getLastActivityDate())
                .build();
    }
}
