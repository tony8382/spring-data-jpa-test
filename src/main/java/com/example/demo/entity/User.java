package com.example.demo.entity;

import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "latest_interest_version", nullable = false)
    @Builder.Default
    private Integer latestInterestVersion = 0;

    @Column(name = "latest_sport_version", nullable = false)
    @Builder.Default
    private Integer latestSportVersion = 0;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public User(String name, String email) {
        this.name = name;
        this.email = email;
        this.latestInterestVersion = 0;
        this.latestSportVersion = 0;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.latestInterestVersion == null) {
            this.latestInterestVersion = 0;
        }
        if (this.latestSportVersion == null) {
            this.latestSportVersion = 0;
        }
    }
}
