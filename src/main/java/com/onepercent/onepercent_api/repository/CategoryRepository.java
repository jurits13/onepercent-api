package com.onepercent.onepercent_api.repository;

import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findByIdInAndUser(Collection<UUID> ids, User user);
    List<Category> findByUser(User user);
    boolean existsByUserAndName(User user, String name);
    Optional<Category> findByIdAndUser(UUID id, User user);
}
