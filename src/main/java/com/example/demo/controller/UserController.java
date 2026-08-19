package com.example.demo.controller;

import com.example.demo.dto.*;
import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // Get all users with their latest version interests and sports
    @GetMapping
    public List<UserResponseDto> getAllUsers() {
        return userService.getAllUsers();
    }

    // Get user by ID with latest version interests and sports
    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDto> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Create new user
    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody User user) {
        if (userService.existsByEmail(user.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Email already exists: " + user.getEmail());
        }
        UserResponseDto savedUser = userService.createUser(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedUser);
    }

    // Update user basic details
    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDto> updateUser(@PathVariable Long id, @RequestBody User userDetails) {
        return userService.updateUser(id, userDetails)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Delete user
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        if (userService.deleteUser(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    // --- Interests Endpoints ---

    @PostMapping("/{id}/interests")
    public ResponseEntity<UserResponseDto> updateUserInterests(
            @PathVariable Long id,
            @RequestBody UserInterestRequestDto request) {
        List<String> interests = request != null ? request.getInterests() : null;
        return userService.updateUserInterests(id, interests)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/interests")
    public ResponseEntity<List<String>> getLatestUserInterests(@PathVariable Long id) {
        return userService.getLatestUserInterests(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/interests/history")
    public ResponseEntity<List<UserInterestHistoryDto>> getUserInterestHistory(@PathVariable Long id) {
        return userService.getUserInterestHistory(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // --- Sports Endpoints ---

    @PostMapping("/{id}/sports")
    public ResponseEntity<UserResponseDto> updateUserSports(
            @PathVariable Long id,
            @RequestBody UserSportRequestDto request) {
        List<String> sports = request != null ? request.getSports() : null;
        return userService.updateUserSports(id, sports)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/sports")
    public ResponseEntity<List<String>> getLatestUserSports(@PathVariable Long id) {
        return userService.getLatestUserSports(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/sports/history")
    public ResponseEntity<List<UserSportHistoryDto>> getUserSportHistory(@PathVariable Long id) {
        return userService.getUserSportHistory(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
