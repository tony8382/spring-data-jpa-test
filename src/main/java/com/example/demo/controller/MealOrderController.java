package com.example.demo.controller;

import com.example.demo.dto.CreateMealOrderRequestDto;
import com.example.demo.dto.MealOrderResponseDto;
import com.example.demo.service.MealOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class MealOrderController {

    private final MealOrderService mealOrderService;

    // Create a new meal order for a user
    @PostMapping("/api/users/{userId}/orders")
    public ResponseEntity<MealOrderResponseDto> createMealOrder(
            @PathVariable Long userId,
            @RequestBody CreateMealOrderRequestDto request) {
        return mealOrderService.createMealOrder(userId, request)
                .map(order -> ResponseEntity.status(HttpStatus.CREATED).body(order))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Get all meal orders for a user
    @GetMapping("/api/users/{userId}/orders")
    public ResponseEntity<List<MealOrderResponseDto>> getMealOrdersByUserId(@PathVariable Long userId) {
        List<MealOrderResponseDto> orders = mealOrderService.getMealOrdersByUserId(userId);
        return ResponseEntity.ok(orders);
    }

    // Get meal order by business orderNo (e.g. ORD_ALEXCHEN_20260819001)
    @GetMapping("/api/orders/{orderNo}")
    public ResponseEntity<MealOrderResponseDto> getMealOrderByOrderNo(@PathVariable String orderNo) {
        return mealOrderService.getMealOrderByOrderNo(orderNo)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
