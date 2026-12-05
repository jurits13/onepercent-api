package com.onepercent.onepercent_api.repository;

import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GrowthLogRepository extends JpaRepository<GrowthLog, UUID> {
    boolean existsByUserAndDate(User user, LocalDate date);
    Optional<GrowthLog> findByUserAndDate(User user, LocalDate date);
    List<GrowthLog> findByUserOrderByDateDesc(User user);
    long countByUser(User user);
    Optional<GrowthLog> findByIdAndUser(UUID id, User user);
    List<GrowthLog> findByUserAndCategoriesContaining(User user, Category category);
}
