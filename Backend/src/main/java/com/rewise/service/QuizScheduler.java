package com.rewise.service;

import com.rewise.repository.UserPreferenceRepository;
import com.rewise.model.UserPreference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class QuizScheduler {

    private final UserPreferenceRepository userPreferenceRepository;
    private final DailyQuizService dailyQuizService;
    private final NotificationService notificationService;

    @Scheduled(cron = "0 * * * * *")
    public void generateScheduledQuizzes() {
        LocalTime now = LocalTime.now().truncatedTo(ChronoUnit.MINUTES);
        log.debug("Scheduler running at {}", now);

        List<UserPreference> preferences = userPreferenceRepository.findByPreferredTimeAndActiveTrue(now);

        if (preferences.isEmpty()) {
            log.debug("No users matched for time {}", now);
            return;
        }

        // Deduplicate by user (a user might have multiple preferences at the same time)
        preferences.stream()
                .map(UserPreference::getUser)
                .distinct()
                .forEach(user -> {
                    try {
                        dailyQuizService.generateDailyQuiz(user.getId());
                        log.info("Scheduled daily quiz generated for user: {}", user.getEmail());
                        notificationService.sendDailyQuizNotification(user);
                    } catch (Exception e) {
                        log.error("Failed to generate scheduled quiz for user {}: {}", user.getEmail(), e.getMessage());
                    }
                });
    }
}
