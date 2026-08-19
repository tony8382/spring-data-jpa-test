package com.example.demo.repository;

import com.example.demo.entity.UserInterest;
import com.example.demo.entity.UserInterestId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserInterestRepository extends JpaRepository<UserInterest, UserInterestId> {

    @Query("SELECT MAX(ui.version) FROM UserInterest ui WHERE ui.userId = :userId")
    Optional<Integer> findMaxVersionByUserId(@Param("userId") Long userId);

    List<UserInterest> findByUserIdAndVersion(Long userId, Integer version);

    List<UserInterest> findByUserIdOrderByVersionDesc(Long userId);
}
