package com.example.demo.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MealOrderResponseDto {

    private Long id;
    private String orderNo;
    private Long userId;
    private String userNameSnapshot;
    private String itemName;
    private Integer amount;
    private LocalDate orderDate;
    private Integer dailySeq;
    private LocalDateTime createdAt;
}
