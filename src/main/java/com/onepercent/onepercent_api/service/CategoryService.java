package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.CreateCategoryRequest;
import com.onepercent.onepercent_api.dto.response.CategoryResponse;
import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.exception.CategoryAlreadyExistsException;
import com.onepercent.onepercent_api.repository.CategoryRepository;
import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.exception.ResourceNotFoundException;
import com.onepercent.onepercent_api.repository.GrowthLogRepository;
import java.util.UUID;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final GrowthLogRepository growthLogRepository;

    public CategoryService(CategoryRepository categoryRepository, GrowthLogRepository growthLogRepository) {
        this.categoryRepository = categoryRepository;
        this.growthLogRepository = growthLogRepository;
    }

    @Transactional
    public CategoryResponse createCategory(User user, CreateCategoryRequest request) {

        if (categoryRepository.existsByUserAndName(user, request.getName())) {
            throw new CategoryAlreadyExistsException("This category already exists.");
        }

        Category category = new Category();
        category.setUser(user);
        category.setName(request.getName());

        Category saved = categoryRepository.save(category);
        return new CategoryResponse(saved.getId(), saved.getName());
    }


    @Transactional
    public List<CategoryResponse> getCategories(User user) {
        return categoryRepository.findByUser(user).stream().map(category -> new CategoryResponse(
            category.getId(),
                category.getName()
        )).toList();
    }

    @Transactional
    public CategoryResponse renameCategory(User user, UUID categoryId, CreateCategoryRequest request) {
        Category category = categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        // Renaming to the same name is a no-op; renaming to another existing name is a conflict
        if (!category.getName().equals(request.getName())
                && categoryRepository.existsByUserAndName(user, request.getName())) {
            throw new CategoryAlreadyExistsException("This category already exists.");
        }

        category.setName(request.getName());
        Category saved = categoryRepository.save(category);
        return new CategoryResponse(saved.getId(), saved.getName());
    }

    @Transactional
    public void deleteCategory(User user, UUID categoryId) {
        Category category = categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        // Detach the category from the user's logs first; the logs themselves are kept
        List<GrowthLog> logs = growthLogRepository.findByUserAndCategoriesContaining(user, category);
        for (GrowthLog log : logs) {
            log.getCategories().removeIf(c -> c.getId().equals(categoryId));
        }
        growthLogRepository.saveAll(logs);

        categoryRepository.delete(category);
    }
}
