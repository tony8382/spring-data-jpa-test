package com.example.demo.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserInterestHistoryDto {

    private Integer version;
    private LocalDateTime createdAt;
    private List<String> interests;
}
