package com.example.demo.repository;

import com.example.demo.entity.UserSport;
import com.example.demo.entity.UserSportId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserSportRepository extends JpaRepository<UserSport, UserSportId> {

    List<UserSport> findByUserIdAndVersion(Long userId, Integer version);

    List<UserSport> findByUserIdOrderByVersionDesc(Long userId);
}
