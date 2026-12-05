package com.onepercent.onepercent_api.controller;

import com.onepercent.onepercent_api.dto.request.CreateCategoryRequest;
import com.onepercent.onepercent_api.dto.response.CategoryResponse;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CreateCategoryRequest request, @AuthenticationPrincipal User user) {
        CategoryResponse response = categoryService.createCategory(user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getCategories(@AuthenticationPrincipal User user) {
        List<CategoryResponse> response = categoryService.getCategories(user);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> renameCategory(@PathVariable UUID id, @Valid @RequestBody CreateCategoryRequest request, @AuthenticationPrincipal User user) {
        CategoryResponse response = categoryService.renameCategory(user, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable UUID id, @AuthenticationPrincipal User user) {
        categoryService.deleteCategory(user, id);
        return ResponseEntity.noContent().build();
    }
}
