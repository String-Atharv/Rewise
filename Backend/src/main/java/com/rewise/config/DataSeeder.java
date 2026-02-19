package com.rewise.config;

import com.rewise.model.Topic;
import com.rewise.repository.TopicRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class DataSeeder implements CommandLineRunner {

        private final TopicRepository topicRepository;

        @Override
        public void run(String... args) {
                if (topicRepository.count() > 0) {
                        log.info("Data already seeded, skipping.");
                        return;
                }

                log.info("Seeding initial topics...");

                // ─── Topics ───
                topicRepository.save(Topic.builder().name("Java")
                                .description("Core Java concepts including OOP, collections, multithreading, and JVM internals")
                                .build());
                topicRepository.save(Topic.builder().name("Spring Boot")
                                .description("Spring Boot framework including dependency injection, REST APIs, and security")
                                .build());
                topicRepository.save(Topic.builder().name("SQL")
                                .description("SQL fundamentals including joins, subqueries, indexing, and normalization")
                                .build());

                log.info("Seeding complete! {} topics created. Concepts and questions will be AI-generated.",
                                topicRepository.count());
        }
}
