package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.entity.User;
import com.example.demo.entity.UserInterest;
import com.example.demo.entity.UserSport;
import com.example.demo.repository.UserInterestRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.UserSportRepository;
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
    private final UserSportRepository userSportRepository;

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

    // --- Interest Operations ---

    @Transactional
    public Optional<UserResponseDto> updateUserInterests(Long userId, List<String> interestNames) {
        if (!userRepository.existsById(userId)) {
            return Optional.empty();
        }

        userRepository.incrementInterestVersion(userId);
        User user = userRepository.findById(userId).get();
        int nextVersion = user.getLatestInterestVersion();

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
        Integer latestVersion = user.getLatestInterestVersion();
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

    // --- Sport Operations ---

    @Transactional
    public Optional<UserResponseDto> updateUserSports(Long userId, List<String> sportNames) {
        if (!userRepository.existsById(userId)) {
            return Optional.empty();
        }

        userRepository.incrementSportVersion(userId);
        User user = userRepository.findById(userId).get();
        int nextVersion = user.getLatestSportVersion();

        if (sportNames != null && !sportNames.isEmpty()) {
            List<UserSport> newSports = sportNames.stream()
                    .map(name -> new UserSport(userId, name, nextVersion))
                    .collect(Collectors.toList());
            userSportRepository.saveAll(newSports);
        }

        return Optional.of(mapToUserResponseDto(user));
    }

    public Optional<List<String>> getLatestUserSports(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            return Optional.empty();
        }

        User user = userOpt.get();
        Integer latestVersion = user.getLatestSportVersion();
        if (latestVersion == null || latestVersion == 0) {
            return Optional.of(Collections.emptyList());
        }

        List<UserSport> latestSports = userSportRepository.findByUserIdAndVersion(userId, latestVersion);
        List<String> result = latestSports.stream()
                .map(UserSport::getSportName)
                .collect(Collectors.toList());

        return Optional.of(result);
    }

    public Optional<List<UserSportHistoryDto>> getUserSportHistory(Long userId) {
        if (!userRepository.existsById(userId)) {
            return Optional.empty();
        }

        List<UserSport> allSports = userSportRepository.findByUserIdOrderByVersionDesc(userId);

        Map<Integer, List<UserSport>> groupedByVersion = allSports.stream()
                .collect(Collectors.groupingBy(UserSport::getVersion, LinkedHashMap::new, Collectors.toList()));

        List<UserSportHistoryDto> historyList = new ArrayList<>();
        groupedByVersion.forEach((version, list) -> {
            LocalDateTime createdAt = list.isEmpty() ? null : list.get(0).getCreatedAt();
            List<String> names = list.stream().map(UserSport::getSportName).collect(Collectors.toList());
            historyList.add(new UserSportHistoryDto(version, createdAt, names));
        });

        return Optional.of(historyList);
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    private UserResponseDto mapToUserResponseDto(User user) {
        Long userId = user.getId();
        Integer latestInterestVer = user.getLatestInterestVersion() != null ? user.getLatestInterestVersion() : 0;
        Integer latestSportVer = user.getLatestSportVersion() != null ? user.getLatestSportVersion() : 0;

        List<String> interests = Collections.emptyList();
        if (latestInterestVer > 0) {
            interests = userInterestRepository.findByUserIdAndVersion(userId, latestInterestVer)
                    .stream().map(UserInterest::getInterestName).collect(Collectors.toList());
        }

        List<String> sports = Collections.emptyList();
        if (latestSportVer > 0) {
            sports = userSportRepository.findByUserIdAndVersion(userId, latestSportVer)
                    .stream().map(UserSport::getSportName).collect(Collectors.toList());
        }

        return UserResponseDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .createdAt(user.getCreatedAt())
                .latestInterestVersion(latestInterestVer)
                .latestSportVersion(latestSportVer)
                .interests(interests)
                .sports(sports)
                .build();
    }
}
