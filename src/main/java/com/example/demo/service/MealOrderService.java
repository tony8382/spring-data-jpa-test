package com.example.demo.service;

import com.example.demo.dto.CreateMealOrderRequestDto;
import com.example.demo.dto.MealOrderResponseDto;
import com.example.demo.entity.MealOrder;
import com.example.demo.entity.User;
import com.example.demo.entity.UserDailyOrderSeq;
import com.example.demo.entity.UserDailyOrderSeqId;
import com.example.demo.repository.MealOrderRepository;
import com.example.demo.repository.UserDailyOrderSeqRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MealOrderService {

    private final MealOrderRepository mealOrderRepository;
    private final UserDailyOrderSeqRepository seqRepository;
    private final UserRepository userRepository;

    @Transactional
    public Optional<MealOrderResponseDto> createMealOrder(Long userId, CreateMealOrderRequestDto request) {
        // Pessimistic write lock on the user row to serialize concurrent order creation
        // for the same user. This prevents the "first order of day" race condition where
        // two threads both see rowsUpdated=0 and both try to INSERT seq=1 simultaneously.
        Optional<User> userOpt = userRepository.findByIdWithLock(userId);
        if (!userOpt.isPresent()) {
            return Optional.empty();
        }

        User user = userOpt.get();
        LocalDate orderDate = request.getOrderDate() != null ? request.getOrderDate() : LocalDate.now();

        // 1. Sanitize user name for order number (remove non-alphanumeric, convert to uppercase)
        String cleanUsername = user.getName().replaceAll("[^a-zA-Z0-9]", "").toUpperCase();
        if (cleanUsername.isEmpty()) {
            cleanUsername = "U" + userId;
        }

        // 2. Atomic increment per-user per-day sequence
        //    Try UPDATE first. If 0 rows affected, this (userId, orderDate) has no row yet -> INSERT seq=1.
        //    Then re-read the committed seq value.
        int rowsUpdated = seqRepository.incrementSeq(userId, orderDate);
        if (rowsUpdated == 0) {
            // First order of this user on this date: insert the seed row with seq=1
            UserDailyOrderSeq newSeqRow = UserDailyOrderSeq.builder()
                    .userId(userId)
                    .orderDate(orderDate)
                    .seq(1)
                    .build();
            seqRepository.save(newSeqRow);
        }

        // 3. Read back the committed seq (safe after @Modifying(clearAutomatically=true))
        UserDailyOrderSeq seqRow = seqRepository.findById(new UserDailyOrderSeqId(userId, orderDate))
                .orElseThrow(() -> new IllegalStateException("Seq row missing after upsert"));
        int currentSeq = seqRow.getSeq();

        // 4. Format business orderNo: ORD_{USERNAME}_{YYYYMMDD}{SEQ:003d}
        String dateStr = orderDate.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String orderNo = String.format("ORD_%s_%s%03d", cleanUsername, dateStr, currentSeq);

        // 5. Create and save MealOrder
        MealOrder order = MealOrder.builder()
                .orderNo(orderNo)
                .userId(userId)
                .userNameSnapshot(user.getName())
                .itemName(request.getItemName())
                .amount(request.getAmount())
                .orderDate(orderDate)
                .dailySeq(currentSeq)
                .build();

        MealOrder savedOrder = mealOrderRepository.save(order);
        return Optional.of(mapToMealOrderResponseDto(savedOrder));
    }

    public List<MealOrderResponseDto> getMealOrdersByUserId(Long userId) {
        return mealOrderRepository.findByUserIdOrderByOrderDateDescDailySeqDesc(userId)
                .stream()
                .map(this::mapToMealOrderResponseDto)
                .collect(Collectors.toList());
    }

    public Optional<MealOrderResponseDto> getMealOrderByOrderNo(String orderNo) {
        return mealOrderRepository.findByOrderNo(orderNo)
                .map(this::mapToMealOrderResponseDto);
    }

    private MealOrderResponseDto mapToMealOrderResponseDto(MealOrder order) {
        return MealOrderResponseDto.builder()
                .id(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .userNameSnapshot(order.getUserNameSnapshot())
                .itemName(order.getItemName())
                .amount(order.getAmount())
                .orderDate(order.getOrderDate())
                .dailySeq(order.getDailySeq())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
