package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.CreateCategoryRequest;
import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.exception.CategoryAlreadyExistsException;
import com.onepercent.onepercent_api.repository.CategoryRepository;
import com.onepercent.onepercent_api.repository.GrowthLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    CategoryRepository categoryRepository;

    @Mock
    GrowthLogRepository growthLogRepository;

    @InjectMocks
    CategoryService categoryService;

    private User user;
    private Category fitness;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(UUID.randomUUID());

        fitness = new Category();
        fitness.setId(UUID.randomUUID());
        fitness.setName("Fitness");
        fitness.setUser(user);
    }

    @Test
    void renameCategory_toNameThatAlreadyExists_throwsConflict() {
        when(categoryRepository.findByIdAndUser(fitness.getId(), user)).thenReturn(Optional.of(fitness));
        when(categoryRepository.existsByUserAndName(user, "Reading")).thenReturn(true);

        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setName("Reading");

        assertThatThrownBy(() -> categoryService.renameCategory(user, fitness.getId(), request))
                .isInstanceOf(CategoryAlreadyExistsException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void deleteCategory_removesItFromLogsButKeepsTheLogs() {
        GrowthLog log = new GrowthLog();
        log.setCategories(new ArrayList<>(List.of(fitness)));

        when(categoryRepository.findByIdAndUser(fitness.getId(), user)).thenReturn(Optional.of(fitness));
        when(growthLogRepository.findByUserAndCategoriesContaining(user, fitness)).thenReturn(List.of(log));

        categoryService.deleteCategory(user, fitness.getId());

        assertThat(log.getCategories()).isEmpty();
        verify(growthLogRepository).saveAll(List.of(log));
        verify(categoryRepository).delete(fitness);
    }
}
