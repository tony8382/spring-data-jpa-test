package com.example.demo.entity;

import lombok.*;

import javax.persistence.*;
import java.time.LocalDate;

/**
 * Tracks per-user per-day order sequence number.
 * Composite PK: (userId, orderDate)
 *
 * Atomic increment is done via:
 *   UPDATE user_daily_order_seq SET seq = seq + 1 WHERE user_id = ? AND order_date = ?
 *
 * DB places a row-level X-Lock for microseconds - same concurrency pattern as
 * latest_interest_version / latest_sport_version on the users table.
 */
@Entity
@Table(name = "user_daily_order_seq")
@IdClass(UserDailyOrderSeqId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDailyOrderSeq {

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Id
    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "seq", nullable = false)
    private Integer seq;
}
