package com.ensah.nlp.config;

import com.ensah.nlp.entity.User;
import com.ensah.nlp.repository.UserRepository;
import com.ensah.nlp.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserService userService;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername("admin")) {
            userService.createUser("Admin", "System", "admin", "admin@ensah.ma", "admin", User.Role.ADMIN);
            log.info("Default admin created: admin / admin");
        }
        if (!userRepository.existsByUsername("user1")) {
            userService.createUser("User", "One", "user1", "user1@ensah.ma", "user1", User.Role.ANNOTATOR);
            log.info("User1 created: user1 / user1");
        }
        if (!userRepository.existsByUsername("user2")) {
            userService.createUser("User", "Two", "user2", "user2@ensah.ma", "user2", User.Role.ANNOTATOR);
            log.info("User2 created: user2 / user2");
        }
        if (!userRepository.existsByUsername("user3")) {
            userService.createUser("User", "Three", "user3", "user3@ensah.ma", "user3", User.Role.ANNOTATOR);
            log.info("User3 created: user3 / user3");
        }
    }
}
