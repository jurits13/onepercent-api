package com.onepercent.onepercent_api.repository;

import com.onepercent.onepercent_api.entity.Streak;
import com.onepercent.onepercent_api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StreakRepository extends JpaRepository<Streak, UUID> {
    boolean existsByUser(User user);
    Optional<Streak> findByUser(User user);
}
