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

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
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
        assertEquals(2, user.getLatestInterestVersion());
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
        assertEquals(1, updatedV1.get().getLatestInterestVersion());
        assertEquals(2, updatedV1.get().getInterests().size());

        // Step 2: Add Version 2 interests (Update)
        List<String> v2Interests = Arrays.asList("Hiking", "Photography", "Swimming");
        Optional<UserResponseDto> updatedV2 = userService.updateUserInterests(userId, v2Interests);

        assertTrue(updatedV2.isPresent());
        assertEquals(2, updatedV2.get().getLatestInterestVersion());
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
    void testConcurrentUpdateUserInterests() throws Exception {
        // Create a new user for high-concurrency test
        User newUser = new User("Concurrent Test User", "concurrent.test@example.com");
        UserResponseDto createdUser = userService.createUser(newUser);
        Long userId = createdUser.getId();

        int numberOfThreads = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numberOfThreads);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Submit 10 parallel update tasks
        for (int i = 1; i <= numberOfThreads; i++) {
            final int index = i;
            executorService.submit(() -> {
                try {
                    startLatch.await(); // Hold all threads until signal
                    userService.updateUserInterests(userId, Arrays.asList("Interest_A_" + index, "Interest_B_" + index));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                    e.printStackTrace();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        // Fire all 10 threads simultaneously
        startLatch.countDown();
        endLatch.await();
        executorService.shutdown();

        // Verification assertions
        assertEquals(10, successCount.get(), "All 10 parallel requests should succeed without exceptions");
        assertEquals(0, failureCount.get(), "Zero parallel requests should fail");

        // Check final version on User
        UserResponseDto finalUser = userService.getUserById(userId).get();
        assertEquals(10, finalUser.getLatestInterestVersion(), "Final latestInterestVersion should be exactly 10");

        // Check version history has 10 distinct versions
        List<UserInterestHistoryDto> history = userService.getUserInterestHistory(userId).get();
        assertEquals(10, history.size(), "History should contain exactly 10 distinct version entries");
    }
}
