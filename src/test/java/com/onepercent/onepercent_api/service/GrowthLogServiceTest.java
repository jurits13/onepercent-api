package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.CreateLogRequest;
import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.entity.Streak;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.repository.CategoryRepository;
import com.onepercent.onepercent_api.repository.GrowthLogRepository;
import com.onepercent.onepercent_api.repository.StreakRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.exception.ResourceNotFoundException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GrowthLogServiceTest {

    @Mock
    GrowthLogRepository growthLogRepository;

    @Mock
    StreakRepository streakRepository;

    @Mock
    CategoryRepository categoryRepository;

    @InjectMocks
    GrowthLogService growthLogService;

    // Test data, created in setUp()
    private User user;
    CreateLogRequest request;
    LocalDate today;

    @BeforeEach
    void setUp() {

        user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("juri@example.com");
        user.setUsername("juri");
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setCreatedAt(Instant.now());

        request = new CreateLogRequest();
        request.setRawText("I did 30 minutes of meditating in the afternoon");
        request.setImprovedToday(true);
        request.setCategoryIds(List.of());

        today = LocalDate.now();


        // common mocks that most tests need
        when(categoryRepository.findByIdInAndUser(any(), any())).thenReturn(List.of());
        lenient().when(growthLogRepository.existsByUserAndDate(user, today)).thenReturn(false);

        GrowthLog savedLog = new GrowthLog();
        savedLog.setImprovedToday(true);
        savedLog.setRawText("test");
        savedLog.setDate(LocalDate.now());
        savedLog.setCategories(List.of());
        lenient().when(growthLogRepository.save(any())).thenReturn(savedLog);
        lenient().when(streakRepository.save(any())).thenReturn(new Streak());
    }

    @Test
    void createLog_whenFirstEverLog_andImprovedToday_createsStreakWithCorrectValues() {

        when(streakRepository.findByUser(user)).thenReturn(Optional.empty());

        // ACT
        growthLogService.createLog(user, request);

        // ASSERT — capture what was passed to streakRepository.save()
        ArgumentCaptor<Streak> streakCaptor = ArgumentCaptor.forClass(Streak.class);
        verify(streakRepository).save(streakCaptor.capture());
        Streak savedStreak = streakCaptor.getValue();

        assertThat(savedStreak.getCurrentStreak()).isEqualTo(1);
        assertThat(savedStreak.getMultiplier()).isEqualTo(1.01);
        assertThat(savedStreak.getImprovedDaysCount()).isEqualTo(1);
    }

    @Test
    void createLog_whenFirstEverLog_andNotImprovedToday_createsStreakWithMultiplierOne() {

        when(streakRepository.findByUser(user)).thenReturn(Optional.empty());

        request.setImprovedToday(false);

        // ACT
        growthLogService.createLog(user, request);

        // ASSERT — capture what was passed to streakRepository.save()
        ArgumentCaptor<Streak> streakCaptor = ArgumentCaptor.forClass(Streak.class);
        verify(streakRepository).save(streakCaptor.capture());
        Streak savedStreak = streakCaptor.getValue();

        assertThat(savedStreak.getCurrentStreak()).isEqualTo(1);
        assertThat(savedStreak.getMultiplier()).isEqualTo(1.00);
        assertThat(savedStreak.getImprovedDaysCount()).isEqualTo(0);

    }

    @Test
    void createLog_whenLoggedYesterday_incrementsCurrentStreak() {

        Streak streak = new Streak();
        streak.setCurrentStreak(3);
        streak.setLongestStreak(3);
        streak.setLastLogDate(today.minusDays(1));
        streak.setMultiplier(1.030301);
        streak.setImprovedDaysCount(3);

        when(streakRepository.findByUser(user)).thenReturn(Optional.of(streak));

        // ACT
        growthLogService.createLog(user, request);

        // ASSERT — capture what was passed to streakRepository.save()
        ArgumentCaptor<Streak> streakCaptor = ArgumentCaptor.forClass(Streak.class);
        verify(streakRepository).save(streakCaptor.capture());
        Streak savedStreak = streakCaptor.getValue();

        assertThat(savedStreak.getCurrentStreak()).isEqualTo(4);
        assertThat(savedStreak.getLongestStreak()).isEqualTo(4);
        assertThat(savedStreak.getImprovedDaysCount()).isEqualTo(4);
        assertThat(savedStreak.getMultiplier()).isCloseTo(1.04060401, within(0.0001));
    }

    @Test
    void createLog_whenMissedDays_resetsCurrentStreakToOne() {

        Streak streak = new Streak();
        streak.setCurrentStreak(3);
        streak.setLongestStreak(3);
        streak.setLastLogDate(today.minusDays(2));
        streak.setMultiplier(1.030301);
        streak.setImprovedDaysCount(3);

        when(streakRepository.findByUser(user)).thenReturn(Optional.of(streak));

        // ACT
        growthLogService.createLog(user, request);

        // ASSERT — capture what was passed to streakRepository.save()
        ArgumentCaptor<Streak> streakCaptor = ArgumentCaptor.forClass(Streak.class);
        verify(streakRepository).save(streakCaptor.capture());
        Streak savedStreak = streakCaptor.getValue();

        assertThat(savedStreak.getCurrentStreak()).isEqualTo(1);
        assertThat(savedStreak.getLongestStreak()).isEqualTo(3);
        assertThat(savedStreak.getImprovedDaysCount()).isEqualTo(4);
        assertThat(savedStreak.getMultiplier()).isCloseTo(1.04060401, within(0.0001));
    }

    @Test
    void createLog_whenUpdateExistingLog_fromFalseToTrue_incrementsMultiplier() {

        when(growthLogRepository.existsByUserAndDate(user, today)).thenReturn(true);

        // existing log had improvedToday = false
        GrowthLog existingLog = new GrowthLog();
        existingLog.setImprovedToday(false);
        existingLog.setCategories(List.of());
        when(growthLogRepository.findByUserAndDate(user, today))
                .thenReturn(Optional.of(existingLog));

        request.setImprovedToday(true);


        Streak streak = new Streak();
        streak.setCurrentStreak(3);
        streak.setLongestStreak(3);
        streak.setLastLogDate(today);
        streak.setMultiplier(1.0201);
        streak.setImprovedDaysCount(2);

        when(streakRepository.findByUser(user)).thenReturn(Optional.of(streak));

        // ACT
        growthLogService.createLog(user, request);

        // ASSERT — capture what was passed to streakRepository.save()
        ArgumentCaptor<Streak> streakCaptor = ArgumentCaptor.forClass(Streak.class);
        verify(streakRepository).save(streakCaptor.capture());
        Streak savedStreak = streakCaptor.getValue();

        assertThat(savedStreak.getCurrentStreak()).isEqualTo(3);
        assertThat(savedStreak.getLongestStreak()).isEqualTo(3);
        assertThat(savedStreak.getImprovedDaysCount()).isEqualTo(3);
        assertThat(savedStreak.getMultiplier()).isCloseTo(1.030301, within(0.0001));

    }

    @Test
    void createLog_whenUpdateExistingLog_fromTrueToFalse_decrementsMultiplier() {

        when(growthLogRepository.existsByUserAndDate(user, today)).thenReturn(true);

        // existing log had improvedToday = false
        GrowthLog existingLog = new GrowthLog();
        existingLog.setImprovedToday(true);
        existingLog.setCategories(List.of());
        when(growthLogRepository.findByUserAndDate(user, today))
                .thenReturn(Optional.of(existingLog));

        request.setImprovedToday(false);

        Streak streak = new Streak();
        streak.setCurrentStreak(3);
        streak.setLongestStreak(3);
        streak.setLastLogDate(today);
        streak.setMultiplier(1.030301);
        streak.setImprovedDaysCount(3);

        when(streakRepository.findByUser(user)).thenReturn(Optional.of(streak));

        // ACT
        growthLogService.createLog(user, request);

        // ASSERT — capture what was passed to streakRepository.save()
        ArgumentCaptor<Streak> streakCaptor = ArgumentCaptor.forClass(Streak.class);
        verify(streakRepository).save(streakCaptor.capture());
        Streak savedStreak = streakCaptor.getValue();

        assertThat(savedStreak.getCurrentStreak()).isEqualTo(3);
        assertThat(savedStreak.getLongestStreak()).isEqualTo(3);
        assertThat(savedStreak.getImprovedDaysCount()).isEqualTo(2);
        assertThat(savedStreak.getMultiplier()).isCloseTo(1.0201 , within(0.0001));

    }

    @Test
    void createLog_whenCategoryNotFound_throwsAndSavesNothing() {
        request.setCategoryIds(List.of(UUID.randomUUID()));
        // setUp already makes findByIdInAndUser return an empty list

        assertThatThrownBy(() -> growthLogService.createLog(user, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(growthLogRepository, never()).save(any());
        verify(streakRepository, never()).save(any());
    }

    @Test
    void createLog_whenDuplicateCategoryIds_doesNotThrow() {
        UUID uuid = UUID.randomUUID();

        request.setCategoryIds(List.of(uuid, uuid));

        Category category = new Category();
        category.setId(uuid);
        category.setUser(user);
        category.setName("Meditation");

        when(categoryRepository.findByIdInAndUser(any(), any())).thenReturn(List.of(category));

        when(streakRepository.findByUser(user)).thenReturn(Optional.empty());

        assertThatCode(() -> growthLogService.createLog(user, request))
                .doesNotThrowAnyException();

    }

}
