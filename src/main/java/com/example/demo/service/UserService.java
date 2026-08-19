package com.example.demo.service;

import com.example.demo.dto.UserInterestHistoryDto;
import com.example.demo.dto.UserResponseDto;
import com.example.demo.entity.User;
import com.example.demo.entity.UserInterest;
import com.example.demo.repository.UserInterestRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserInterestRepository userInterestRepository;

    public List<UserResponseDto> getAllUsers() {
        List<User> users = userRepository.findAll();
        return users.stream()
                .map(this::mapToUserResponseDto)
                .collect(Collectors.toList());
    }

    public Optional<UserResponseDto> getUserById(Long userId) {
        return userRepository.findById(userId)
                .map(this::mapToUserResponseDto);
    }

    @Transactional
    public UserResponseDto createUser(User user) {
        User savedUser = userRepository.save(user);
        return mapToUserResponseDto(savedUser);
    }

    @Transactional
    public Optional<UserResponseDto> updateUser(Long userId, User userDetails) {
        return userRepository.findById(userId)
                .map(existingUser -> {
                    existingUser.setName(userDetails.getName());
                    if (userDetails.getEmail() != null) {
                        existingUser.setEmail(userDetails.getEmail());
                    }
                    User updated = userRepository.save(existingUser);
                    return mapToUserResponseDto(updated);
                });
    }

    @Transactional
    public boolean deleteUser(Long userId) {
        return userRepository.findById(userId)
                .map(user -> {
                    userRepository.delete(user);
                    return true;
                }).orElse(false);
    }

    @Transactional
    public Optional<UserResponseDto> updateUserInterests(Long userId, List<String> interestNames) {
        if (!userRepository.existsById(userId)) {
            return Optional.empty();
        }

        // 1. Atomic update of latestVersion on users table (SQL: UPDATE users SET latest_version = latest_version + 1 WHERE id = ?)
        userRepository.incrementLatestVersion(userId);

        // 2. Fetch updated User entity with incremented latestVersion
        User user = userRepository.findById(userId).get();
        int nextVersion = user.getLatestVersion();

        // 3. Save new interests under the new version
        if (interestNames != null && !interestNames.isEmpty()) {
            List<UserInterest> newInterests = interestNames.stream()
                    .map(name -> new UserInterest(userId, name, nextVersion))
                    .collect(Collectors.toList());
            userInterestRepository.saveAll(newInterests);
        }

        return Optional.of(mapToUserResponseDto(user));
    }

    public Optional<List<String>> getLatestUserInterests(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            return Optional.empty();
        }

        User user = userOpt.get();
        Integer latestVersion = user.getLatestVersion();
        if (latestVersion == null || latestVersion == 0) {
            return Optional.of(Collections.emptyList());
        }

        List<UserInterest> latestInterests = userInterestRepository.findByUserIdAndVersion(userId, latestVersion);
        List<String> result = latestInterests.stream()
                .map(UserInterest::getInterestName)
                .collect(Collectors.toList());

        return Optional.of(result);
    }

    public Optional<List<UserInterestHistoryDto>> getUserInterestHistory(Long userId) {
        if (!userRepository.existsById(userId)) {
            return Optional.empty();
        }

        List<UserInterest> allInterests = userInterestRepository.findByUserIdOrderByVersionDesc(userId);

        Map<Integer, List<UserInterest>> groupedByVersion = allInterests.stream()
                .collect(Collectors.groupingBy(UserInterest::getVersion, LinkedHashMap::new, Collectors.toList()));

        List<UserInterestHistoryDto> historyList = new ArrayList<>();
        groupedByVersion.forEach((version, list) -> {
            LocalDateTime createdAt = list.isEmpty() ? null : list.get(0).getCreatedAt();
            List<String> names = list.stream().map(UserInterest::getInterestName).collect(Collectors.toList());
            historyList.add(new UserInterestHistoryDto(version, createdAt, names));
        });

        return Optional.of(historyList);
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    private UserResponseDto mapToUserResponseDto(User user) {
        Long userId = user.getId();
        Integer currentVersion = user.getLatestVersion() != null ? user.getLatestVersion() : 0;
        List<String> interests = Collections.emptyList();

        if (currentVersion > 0) {
            List<UserInterest> latestInterests = userInterestRepository.findByUserIdAndVersion(userId, currentVersion);
            interests = latestInterests.stream()
                    .map(UserInterest::getInterestName)
                    .collect(Collectors.toList());
        }

        return UserResponseDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .createdAt(user.getCreatedAt())
                .currentVersion(currentVersion)
                .interests(interests)
                .build();
    }
}
