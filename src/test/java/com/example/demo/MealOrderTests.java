package com.example.demo;

import com.example.demo.dto.CreateMealOrderRequestDto;
import com.example.demo.dto.MealOrderResponseDto;
import com.example.demo.service.MealOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MealOrderTests {

    @Autowired
    private MealOrderService mealOrderService;

    @Test
    @Transactional
    void testSameDaySameUserSeqIncrement() {
        // Alex Chen (User 1) already has seq 001 and 002 from seed data on 2026-08-19
        // Create a new one on the same date - should produce seq 003
        CreateMealOrderRequestDto req = CreateMealOrderRequestDto.builder()
                .itemName("控肉飯")
                .amount(100)
                .orderDate(LocalDate.of(2026, 8, 19))
                .build();

        Optional<MealOrderResponseDto> result = mealOrderService.createMealOrder(1L, req);
        assertTrue(result.isPresent());

        MealOrderResponseDto order = result.get();
        assertEquals("ORD_ALEXCHEN_20260819003", order.getOrderNo());
        assertEquals(3, order.getDailySeq());
        assertEquals("Alex Chen", order.getUserNameSnapshot());
        assertEquals("控肉飯", order.getItemName());
    }

    @Test
    @Transactional
    void testDifferentUsersHaveIndependentDailySeq() {
        // Bob Wang (User 2) already has seq 001 on 2026-08-19
        // Charlie Lin (User 3) has no orders yet
        // Both should start independently from their own count
        LocalDate testDate = LocalDate.of(2026, 8, 19);

        CreateMealOrderRequestDto req = CreateMealOrderRequestDto.builder()
                .itemName("蛋炒飯")
                .amount(80)
                .orderDate(testDate)
                .build();

        // Charlie's first order on this date -> 001
        Optional<MealOrderResponseDto> charlieOrder = mealOrderService.createMealOrder(3L, req);
        assertTrue(charlieOrder.isPresent());
        assertEquals("ORD_CHARLIELIN_20260819001", charlieOrder.get().getOrderNo());
        assertEquals(1, charlieOrder.get().getDailySeq());

        // Bob's second order on same date -> 002 (independent from Charlie)
        Optional<MealOrderResponseDto> bobOrder = mealOrderService.createMealOrder(2L, req);
        assertTrue(bobOrder.isPresent());
        assertEquals("ORD_BOBWANG_20260819002", bobOrder.get().getOrderNo());
        assertEquals(2, bobOrder.get().getDailySeq());
    }

    @Test
    @Transactional
    void testNewDayResetsSeqToOne() {
        Long userId = 1L;

        // Day 1 order
        Optional<MealOrderResponseDto> day1 = mealOrderService.createMealOrder(userId,
                CreateMealOrderRequestDto.builder()
                        .itemName("Day1 便當")
                        .amount(100)
                        .orderDate(LocalDate.of(2026, 8, 20))
                        .build());

        assertTrue(day1.isPresent());
        assertEquals("ORD_ALEXCHEN_20260820001", day1.get().getOrderNo());
        assertEquals(1, day1.get().getDailySeq());

        // Day 2 order - should start from 001 again
        Optional<MealOrderResponseDto> day2 = mealOrderService.createMealOrder(userId,
                CreateMealOrderRequestDto.builder()
                        .itemName("Day2 便當")
                        .amount(120)
                        .orderDate(LocalDate.of(2026, 8, 21))
                        .build());

        assertTrue(day2.isPresent());
        assertEquals("ORD_ALEXCHEN_20260821001", day2.get().getOrderNo());
        assertEquals(1, day2.get().getDailySeq());
    }

    @Test
    void testFindOrderByOrderNo() {
        // Seed data contains ORD_ALEXCHEN_20260819001
        Optional<MealOrderResponseDto> found = mealOrderService.getMealOrderByOrderNo("ORD_ALEXCHEN_20260819001");
        assertTrue(found.isPresent());
        assertEquals(1L, found.get().getUserId());
        assertEquals("雞腿便當", found.get().getItemName());
        assertEquals(120, found.get().getAmount());
        assertEquals(1, found.get().getDailySeq());
    }

    @Test
    void testGetAllOrdersByUser() {
        List<MealOrderResponseDto> alexOrders = mealOrderService.getMealOrdersByUserId(1L);
        // Seed data has 2 orders for Alex on 2026-08-19
        assertTrue(alexOrders.size() >= 2);
        // Should be ordered by date DESC, seq DESC -> 002 first
        assertEquals(2, alexOrders.get(0).getDailySeq());
        assertEquals(1, alexOrders.get(1).getDailySeq());
    }

    @Test
    void testConcurrentOrderCreationForSameUserSameDay() throws Exception {
        // Use Charlie Lin (User 3) who has no seed orders
        Long userId = 3L;
        LocalDate testDate = LocalDate.of(2026, 8, 25);
        int numberOfThreads = 5;

        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);
        List<Future<MealOrderResponseDto>> futures = new ArrayList<>();

        for (int i = 1; i <= numberOfThreads; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                try {
                    startLatch.await();
                    Optional<MealOrderResponseDto> result = mealOrderService.createMealOrder(userId,
                            CreateMealOrderRequestDto.builder()
                                    .itemName("便當_" + idx)
                                    .amount(100 + idx * 10)
                                    .orderDate(testDate)
                                    .build());
                    if (result.isPresent()) {
                        successCount.incrementAndGet();
                        return result.get();
                    }
                    return null;
                } finally {
                    endLatch.countDown();
                }
            }));
        }

        startLatch.countDown();
        endLatch.await();
        executor.shutdown();

        assertEquals(numberOfThreads, successCount.get(), "All concurrent orders should succeed");

        // Verify orders are retrievable and have distinct dailySeq
        List<MealOrderResponseDto> orders = mealOrderService.getMealOrdersByUserId(userId);
        List<MealOrderResponseDto> todayOrders = new ArrayList<>();
        for (MealOrderResponseDto o : orders) {
            if (testDate.equals(o.getOrderDate())) {
                todayOrders.add(o);
            }
        }

        assertEquals(numberOfThreads, todayOrders.size(), "All orders persisted");
        long distinctSeqs = todayOrders.stream().mapToInt(MealOrderResponseDto::getDailySeq).distinct().count();
        assertEquals(numberOfThreads, distinctSeqs, "All daily sequences must be unique: no duplicates");
    }
}
