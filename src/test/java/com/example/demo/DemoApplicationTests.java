package com.example.demo;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DemoApplicationTests {

    @Autowired
    private UserRepository userRepository;

    @Test
    void contextLoads() {
        assertNotNull(userRepository);
    }

    @Test
    void testSeedDataLoaded() {
        List<User> users = userRepository.findAll();
        assertTrue(users.size() >= 3, "Initial seed users should be loaded from data.sql");
    }

    @Test
    void testCreateAndFindUser() {
        User user = new User("David Wu", "david@example.com");
        User savedUser = userRepository.save(user);

        assertNotNull(savedUser.getId());
        Optional<User> found = userRepository.findByEmail("david@example.com");
        assertTrue(found.isPresent());
        assertEquals("David Wu", found.get().getName());
    }
}
