package com.example.demo.entity;

import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class UserSportId implements Serializable {

    private Long userId;
    private String sportName;
    private Integer version;
}
