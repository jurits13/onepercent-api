package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.CreateCategoryRequest;
import com.onepercent.onepercent_api.dto.response.CategoryResponse;
import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.exception.CategoryAlreadyExistsException;
import com.onepercent.onepercent_api.repository.CategoryRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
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
}
