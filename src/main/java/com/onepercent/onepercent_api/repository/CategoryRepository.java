package com.onepercent.onepercent_api.repository;

import com.onepercent.onepercent_api.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findByIdIn(List<UUID> ids);
}
