package com.example.demo.entity;

import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_sports")
@IdClass(UserSportId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSport {

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Id
    @Column(name = "sport_name", nullable = false, length = 100)
    private String sportName;

    @Id
    @Column(nullable = false)
    private Integer version;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public UserSport(Long userId, String sportName, Integer version) {
        this.userId = userId;
        this.sportName = sportName;
        this.version = version;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
