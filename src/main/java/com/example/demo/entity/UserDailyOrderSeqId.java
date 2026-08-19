package com.example.demo.entity;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserDailyOrderSeqId implements Serializable {
    private Long userId;
    private LocalDate orderDate;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserDailyOrderSeqId)) return false;
        UserDailyOrderSeqId that = (UserDailyOrderSeqId) o;
        return Objects.equals(userId, that.userId) && Objects.equals(orderDate, that.orderDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, orderDate);
    }
}
