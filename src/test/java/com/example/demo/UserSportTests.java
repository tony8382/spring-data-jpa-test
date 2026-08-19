package com.example.demo;

import com.example.demo.dto.UserResponseDto;
import com.example.demo.dto.UserSportHistoryDto;
import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class UserSportTests {

    @Autowired
    private UserService userService;

    @Test
    void testUser1HasLatestVersion1SportFromSeedData() {
        Optional<UserResponseDto> userOpt = userService.getUserById(1L);
        assertTrue(userOpt.isPresent());

        UserResponseDto user = userOpt.get();
        assertEquals(1, user.getLatestSportVersion());
        assertEquals(2, user.getSports().size());
        assertTrue(user.getSports().containsAll(Arrays.asList("Swimming", "Cycling")));
    }

    @Test
    void testIndependentVersioningBetweenInterestsAndSports() {
        User newUser = new User("Frank Lin", "frank@example.com");
        UserResponseDto created = userService.createUser(newUser);
        Long userId = created.getId();

        // 1. Add Sports v1 -> latestSportVersion = 1, latestInterestVersion = 0
        userService.updateUserSports(userId, Arrays.asList("Basketball", "Soccer"));
        UserResponseDto step1 = userService.getUserById(userId).get();
        assertEquals(1, step1.getLatestSportVersion());
        assertEquals(0, step1.getLatestInterestVersion());
        assertEquals(2, step1.getSports().size());
        assertEquals(0, step1.getInterests().size());

        // 2. Add Interests v1 -> latestSportVersion = 1, latestInterestVersion = 1
        userService.updateUserInterests(userId, Arrays.asList("Coding"));
        UserResponseDto step2 = userService.getUserById(userId).get();
        assertEquals(1, step2.getLatestSportVersion());
        assertEquals(1, step2.getLatestInterestVersion());
        assertEquals(2, step2.getSports().size());
        assertEquals(1, step2.getInterests().size());

        // 3. Update Sports v2 -> latestSportVersion = 2, latestInterestVersion = 1 (Independent!)
        userService.updateUserSports(userId, Arrays.asList("Basketball", "Tennis", "Golf"));
        UserResponseDto step3 = userService.getUserById(userId).get();
        assertEquals(2, step3.getLatestSportVersion());
        assertEquals(1, step3.getLatestInterestVersion());
        assertEquals(3, step3.getSports().size());
        assertEquals(1, step3.getInterests().size());

        // Verify Sports history
        List<UserSportHistoryDto> sportHistory = userService.getUserSportHistory(userId).get();
        assertEquals(2, sportHistory.size());
        assertEquals(2, sportHistory.get(0).getVersion());
        assertEquals(3, sportHistory.get(0).getSports().size());
    }
}
