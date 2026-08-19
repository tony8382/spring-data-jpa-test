package com.example.demo.repository;

import com.example.demo.entity.MealOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MealOrderRepository extends JpaRepository<MealOrder, Long> {

    @Query("SELECT MAX(o.dailySeq) FROM MealOrder o WHERE o.userId = :userId AND o.orderDate = :orderDate")
    Optional<Integer> findMaxDailySeqByUserIdAndOrderDate(@Param("userId") Long userId, @Param("orderDate") LocalDate orderDate);

    List<MealOrder> findByUserIdOrderByOrderDateDescDailySeqDesc(Long userId);

    Optional<MealOrder> findByOrderNo(String orderNo);
}
