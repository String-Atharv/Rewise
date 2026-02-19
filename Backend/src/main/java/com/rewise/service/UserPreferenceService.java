package com.rewise.service;

import com.rewise.dto.CreatePreferenceRequest;
import com.rewise.dto.UserPreferenceDto;
import com.rewise.exception.BadRequestException;
import com.rewise.exception.ResourceNotFoundException;
import com.rewise.model.Concept;
import com.rewise.model.Topic;
import com.rewise.model.User;
import com.rewise.model.UserPreference;
import com.rewise.repository.ConceptRepository;
import com.rewise.repository.TopicRepository;
import com.rewise.repository.UserPreferenceRepository;
import com.rewise.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class UserPreferenceService {

    private final UserPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;
    private final GeminiService geminiService;
    private final ConceptRepository conceptRepository;

    @Transactional
    public UserPreferenceDto addPreference(Long userId, CreatePreferenceRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String topicName = request.getTopicName().trim();

        // Find or create the topic
        Topic topic = topicRepository.findByName(topicName)
                .orElseGet(() -> {
                    log.info("Creating new topic: {}", topicName);
                    return topicRepository.save(
                            Topic.builder().name(topicName).description("User-created topic: " + topicName).build());
                });

        // Deactivate any existing active preferences for this user
        List<UserPreference> activePrefs = preferenceRepository.findByUserIdAndActiveTrue(userId);
        for (UserPreference p : activePrefs) {
            p.setActive(false);
            preferenceRepository.save(p);
        }

        UserPreference preference = UserPreference.builder()
                .user(user)
                .topic(topic)
                .difficulty(request.getDifficulty())
                .preferredTime(request.getPreferredTime())
                .durationDays(request.getDurationDays())
                .startDate(LocalDate.now())
                .active(true)
                .build();

        UserPreference saved = preferenceRepository.save(preference);
        log.info("Saved preference #{} for user #{}, topic: {}", saved.getId(), userId, topicName);

        // Generate concepts if none exist for this topic
        if (conceptRepository.findByTopicId(topic.getId()).isEmpty()) {
            log.info("Generating concepts for topic '{}' ({} day plan)...", topicName, request.getDurationDays());
            List<String> conceptNames = geminiService.generateConcepts(
                    topicName, request.getDurationDays(), request.getDifficulty().name());
            List<Concept> concepts = conceptNames.stream()
                    .map(name -> Concept.builder().name(name).topic(topic).build())
                    .toList();
            conceptRepository.saveAll(concepts);
            log.info("Generated {} concepts for topic '{}'", concepts.size(), topicName);
        }

        return toDto(saved);
    }

    private UserPreferenceDto toDto(UserPreference pref) {
        return UserPreferenceDto.builder()
                .id(pref.getId())
                .topicId(pref.getTopic().getId())
                .topicName(pref.getTopic().getName())
                .difficulty(pref.getDifficulty())
                .preferredTime(pref.getPreferredTime())
                .durationDays(pref.getDurationDays())
                .startDate(pref.getStartDate())
                .active(pref.isActive())
                .build();
    }

    public List<UserPreferenceDto> getPreferences(Long userId) {
        return preferenceRepository.findByUserId(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public UserPreferenceDto updatePreference(Long userId, Long preferenceId, CreatePreferenceRequest request) {
        UserPreference preference = preferenceRepository.findById(preferenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Preference not found"));

        if (!preference.getUser().getId().equals(userId)) {
            throw new BadRequestException("This preference does not belong to you");
        }

        preference.setDifficulty(request.getDifficulty());
        if (request.getPreferredTime() != null) {
            preference.setPreferredTime(request.getPreferredTime());
        }

        return toDto(preferenceRepository.save(preference));
    }

    @Transactional
    public void deletePreference(Long userId, Long preferenceId) {
        UserPreference preference = preferenceRepository.findById(preferenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Preference not found"));

        if (!preference.getUser().getId().equals(userId)) {
            throw new BadRequestException("This preference does not belong to you");
        }

        preferenceRepository.delete(preference);
        log.info("Deleted preference {}", preferenceId);
    }

    @Transactional
    public UserPreferenceDto activatePreference(Long userId, Long preferenceId) {
        UserPreference preference = preferenceRepository.findById(preferenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Preference not found"));

        if (!preference.getUser().getId().equals(userId)) {
            throw new BadRequestException("This preference does not belong to you");
        }

        // Deactivate all others
        List<UserPreference> userPreferences = preferenceRepository.findByUserId(userId);
        userPreferences.forEach(p -> p.setActive(false));

        // Activate target
        preference.setActive(true);
        return toDto(preferenceRepository.save(preference));
    }
}
