package com.rewise.service;

import com.rewise.dto.TopicDto;
import com.rewise.exception.ResourceNotFoundException;
import com.rewise.model.Topic;
import com.rewise.repository.TopicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@SuppressWarnings("null")
public class TopicService {

    private final TopicRepository topicRepository;

    public List<TopicDto> getAllTopics() {
        return topicRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public TopicDto getTopicById(Long id) {
        Topic topic = topicRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found with id: " + id));
        return toDto(topic);
    }

    private TopicDto toDto(Topic topic) {
        return TopicDto.builder()
                .id(topic.getId())
                .name(topic.getName())
                .description(topic.getDescription())
                .iconUrl(topic.getIconUrl())
                .build();
    }
}
