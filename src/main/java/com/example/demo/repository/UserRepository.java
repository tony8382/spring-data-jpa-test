package com.example.demo.repository;

import com.example.demo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /**
     * Lock the user row (SELECT ... FOR UPDATE) to serialize concurrent order creation.
     * Two threads creating an order for the same user will queue at this lock,
     * preventing the "first order of day" race condition in UserDailyOrderSeq.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdWithLock(@Param("id") Long id);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE User u SET u.latestInterestVersion = u.latestInterestVersion + 1 WHERE u.id = :userId")
    int incrementInterestVersion(@Param("userId") Long userId);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE User u SET u.latestSportVersion = u.latestSportVersion + 1 WHERE u.id = :userId")
    int incrementSportVersion(@Param("userId") Long userId);
}
