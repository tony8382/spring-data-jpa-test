package com.example.demo.repository;

import com.example.demo.entity.UserDailyOrderSeq;
import com.example.demo.entity.UserDailyOrderSeqId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface UserDailyOrderSeqRepository extends JpaRepository<UserDailyOrderSeq, UserDailyOrderSeqId> {

    /**
     * Atomically increment seq for (userId, orderDate) by 1.
     * DB places a row-level X-Lock for microseconds.
     * Returns the number of rows updated (0 = no row exists yet, need to insert first).
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE UserDailyOrderSeq s SET s.seq = s.seq + 1 WHERE s.userId = :userId AND s.orderDate = :orderDate")
    int incrementSeq(@Param("userId") Long userId, @Param("orderDate") LocalDate orderDate);
}
