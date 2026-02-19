package com.rewise.controller;

import com.rewise.dto.CreatePreferenceRequest;
import com.rewise.dto.UserPreferenceDto;
import com.rewise.model.User;
import com.rewise.service.UserPreferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/preferences")
@RequiredArgsConstructor
@Slf4j
public class UserPreferenceController {

    private final UserPreferenceService preferenceService;

    @PostMapping
    public ResponseEntity<UserPreferenceDto> addPreference(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreatePreferenceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(preferenceService.addPreference(user.getId(), request));
    }

    @GetMapping
    public ResponseEntity<List<UserPreferenceDto>> getPreferences(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(preferenceService.getPreferences(user.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserPreferenceDto> updatePreference(
            @AuthenticationPrincipal User user,
            @PathVariable Long id,
            @Valid @RequestBody CreatePreferenceRequest request) {
        return ResponseEntity.ok(preferenceService.updatePreference(user.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePreference(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        log.info("Request to delete preference {} for user {}", id, user.getEmail());
        preferenceService.deletePreference(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/activate")
    public ResponseEntity<UserPreferenceDto> activatePreference(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        return ResponseEntity.ok(preferenceService.activatePreference(user.getId(), id));
    }
}
