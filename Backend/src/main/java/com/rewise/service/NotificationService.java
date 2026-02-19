package com.rewise.service;

import com.google.firebase.messaging.*;
import com.rewise.model.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    public void sendDailyQuizNotification(User user) {
        if (user.getFcmToken() == null || user.getFcmToken().isEmpty()) {
            log.debug("User {} has no FCM token. Skipping notification.", user.getEmail());
            return;
        }

        try {
            // Build message with WebPush config for PWA
            Message message = Message.builder()
                    .setToken(user.getFcmToken())
                    .setNotification(Notification.builder()
                            .setTitle("Rewise Daily Quiz 🔥")
                            .setBody("Your 8-question quiz is ready. Keep your streak alive!")
                            .build())
                    .setWebpushConfig(WebpushConfig.builder()
                            .setFcmOptions(WebpushFcmOptions.builder()
                                    .setLink("/quiz/today")
                                    .build())
                            .setNotification(WebpushNotification.builder()
                                    .setIcon("/pwa-192x192.png") // Assuming Vite PWA default or similar
                                    .build())
                            .build())
                    .build();

            String response = FirebaseMessaging.getInstance().send(message);
            log.info("Sent notification to user {}: {}", user.getEmail(), response);
        } catch (Exception e) {
            log.error("Failed to send notification to user {}: {}", user.getEmail(), e.getMessage());
        }
    }
}
