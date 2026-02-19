package com.rewise.controller;

import com.rewise.model.User;
import com.rewise.repository.UserRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @PostMapping("/register-token")
    public ResponseEntity<Void> registerToken(
            @AuthenticationPrincipal User user,
            @RequestBody TokenRequest request) {

        user.setFcmToken(request.getToken());
        userRepository.save(user);

        return ResponseEntity.ok().build();
    }

    @Data
    public static class TokenRequest {
        private String token;
    }
}
