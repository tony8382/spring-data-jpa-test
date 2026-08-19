package com.example.demo;

import com.example.demo.dto.UserInterestHistoryDto;
import com.example.demo.dto.UserResponseDto;
import com.example.demo.entity.User;
import com.example.demo.entity.UserInterest;
import com.example.demo.repository.UserInterestRepository;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UserInterestTests {

    @Autowired
    private UserService userService;

    @Autowired
    private UserInterestRepository userInterestRepository;

    @Test
    void testUser1HasLatestVersion2InterestsFromSeedData() {
        Optional<UserResponseDto> userOpt = userService.getUserById(1L);
        assertTrue(userOpt.isPresent());

        UserResponseDto user = userOpt.get();
        assertEquals(2, user.getCurrentVersion());
        assertEquals(3, user.getInterests().size());
        assertTrue(user.getInterests().containsAll(Arrays.asList("Coding", "Reading", "Music")));
    }

    @Test
    void testAddInterestsIncrementsVersionAndPreservesHistory() {
        // Create new user
        User newUser = new User("David Wu", "david.test@example.com");
        UserResponseDto createdUser = userService.createUser(newUser);
        Long userId = createdUser.getId();

        // Step 1: Add Version 1 interests
        List<String> v1Interests = Arrays.asList("Hiking", "Cooking");
        Optional<UserResponseDto> updatedV1 = userService.updateUserInterests(userId, v1Interests);

        assertTrue(updatedV1.isPresent());
        assertEquals(1, updatedV1.get().getCurrentVersion());
        assertEquals(2, updatedV1.get().getInterests().size());

        // Step 2: Add Version 2 interests (Update)
        List<String> v2Interests = Arrays.asList("Hiking", "Photography", "Swimming");
        Optional<UserResponseDto> updatedV2 = userService.updateUserInterests(userId, v2Interests);

        assertTrue(updatedV2.isPresent());
        assertEquals(2, updatedV2.get().getCurrentVersion());
        assertEquals(3, updatedV2.get().getInterests().size());
        assertTrue(updatedV2.get().getInterests().containsAll(Arrays.asList("Hiking", "Photography", "Swimming")));

        // Step 3: Verify History Retention (Both V1 and V2 records exist in database)
        List<UserInterest> allRecordsInDb = userInterestRepository.findByUserIdOrderByVersionDesc(userId);
        assertEquals(5, allRecordsInDb.size(), "Total 5 interest entries across V1 (2 entries) and V2 (3 entries) should exist");

        // Step 4: Verify History DTO Endpoint Logic
        Optional<List<UserInterestHistoryDto>> historyOpt = userService.getUserInterestHistory(userId);
        assertTrue(historyOpt.isPresent());
        List<UserInterestHistoryDto> history = historyOpt.get();

        assertEquals(2, history.size());
        assertEquals(2, history.get(0).getVersion());
        assertEquals(3, history.get(0).getInterests().size());
        assertEquals(1, history.get(1).getVersion());
        assertEquals(2, history.get(1).getInterests().size());
    }

    @Test
    void testMaxVersionDerivation() {
        User newUser = new User("Eve Lee", "eve.test@example.com");
        UserResponseDto created = userService.createUser(newUser);
        Long userId = created.getId();

        // No interests yet -> version 0
        assertEquals(0, userService.getUserById(userId).get().getCurrentVersion());

        // Version 1
        userService.updateUserInterests(userId, Arrays.asList("Art"));
        assertEquals(1, userService.getUserById(userId).get().getCurrentVersion());

        // Version 2
        userService.updateUserInterests(userId, Arrays.asList("Art", "Design"));
        assertEquals(2, userService.getUserById(userId).get().getCurrentVersion());

        // Version 3
        userService.updateUserInterests(userId, Arrays.asList("AI", "Robotics"));
        UserResponseDto latest = userService.getUserById(userId).get();

        assertEquals(3, latest.getCurrentVersion());
        assertEquals(2, latest.getInterests().size());
        assertTrue(latest.getInterests().containsAll(Arrays.asList("AI", "Robotics")));
    }
}
