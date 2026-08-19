package com.example.demo.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateMealOrderRequestDto {

    private String itemName;
    private Integer amount;
    private LocalDate orderDate;
}
