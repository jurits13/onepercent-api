package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.CreateLogRequest;
import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.entity.Streak;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.exception.ResourceNotFoundException;
import com.onepercent.onepercent_api.repository.CategoryRepository;
import com.onepercent.onepercent_api.repository.GrowthLogRepository;
import com.onepercent.onepercent_api.repository.StreakRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests for editing and deleting logs, which recalculate the streak from the full history.
 */
@ExtendWith(MockitoExtension.class)
class GrowthLogServiceEditTest {

    @Mock
    GrowthLogRepository growthLogRepository;

    @Mock
    StreakRepository streakRepository;

    @Mock
    CategoryRepository categoryRepository;

    @InjectMocks
    GrowthLogService growthLogService;

    private User user;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("juri@example.com");
        user.setUsername("juri");
        today = LocalDate.now();
    }

    private GrowthLog log(LocalDate date, boolean improved) {
        GrowthLog log = new GrowthLog();
        log.setId(UUID.randomUUID());
        log.setUser(user);
        log.setDate(date);
        log.setRawText("entry for " + date);
        log.setImprovedToday(improved);
        log.setCategories(new ArrayList<>());
        return log;
    }

    @Test
    void recalculateStreak_findsCurrentAndLongestRunInHistory() {
        // newest first: a 2-day run ending today, then a gap, then an older 3-day run
        List<GrowthLog> logs = List.of(
                log(today, true),
                log(today.minusDays(1), false),
                log(today.minusDays(5), true),
                log(today.minusDays(6), true),
                log(today.minusDays(7), false)
        );
        when(growthLogRepository.findByUserOrderByDateDesc(user)).thenReturn(logs);
        when(streakRepository.findByUser(user)).thenReturn(Optional.of(new Streak()));
        when(streakRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Streak streak = growthLogService.recalculateStreak(user);

        assertThat(streak.getCurrentStreak()).isEqualTo(2);
        assertThat(streak.getLongestStreak()).isEqualTo(3);
        assertThat(streak.getLastLogDate()).isEqualTo(today);
        assertThat(streak.getImprovedDaysCount()).isEqualTo(3);
        assertThat(streak.getMultiplier()).isCloseTo(1.030301, within(0.0001));
    }

    @Test
    void updateLog_whenPastDayMarkedImproved_increasesMultiplier() {
        GrowthLog todayLog = log(today, true);
        GrowthLog yesterdayLog = log(today.minusDays(1), false);

        when(growthLogRepository.findByIdAndUser(yesterdayLog.getId(), user)).thenReturn(Optional.of(yesterdayLog));
        when(categoryRepository.findByIdInAndUser(any(), any())).thenReturn(List.of());
        when(growthLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(growthLogRepository.findByUserOrderByDateDesc(user)).thenReturn(List.of(todayLog, yesterdayLog));
        when(streakRepository.findByUser(user)).thenReturn(Optional.of(new Streak()));
        when(streakRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CreateLogRequest request = new CreateLogRequest();
        request.setRawText("Actually I did go to the gym yesterday");
        request.setImprovedToday(true);

        var response = growthLogService.updateLog(user, yesterdayLog.getId(), request);

        assertThat(yesterdayLog.getRawText()).isEqualTo("Actually I did go to the gym yesterday");
        assertThat(response.getCurrentStreak()).isEqualTo(2);
        assertThat(response.getMultiplier()).isCloseTo(1.0201, within(0.0001));
    }

    @Test
    void updateLog_whenLogNotFoundForUser_throwsNotFound() {
        UUID otherUsersLogId = UUID.randomUUID();
        when(growthLogRepository.findByIdAndUser(otherUsersLogId, user)).thenReturn(Optional.empty());

        CreateLogRequest request = new CreateLogRequest();
        request.setRawText("trying to edit someone else's log");

        assertThatThrownBy(() -> growthLogService.updateLog(user, otherUsersLogId, request))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(growthLogRepository, never()).save(any());
    }

    @Test
    void deleteLog_whenLastRemainingLog_deletesStreak() {
        GrowthLog onlyLog = log(today, true);
        Streak streak = new Streak();

        when(growthLogRepository.findByIdAndUser(onlyLog.getId(), user)).thenReturn(Optional.of(onlyLog));
        when(growthLogRepository.findByUserOrderByDateDesc(user)).thenReturn(List.of());
        when(streakRepository.findByUser(user)).thenReturn(Optional.of(streak));

        growthLogService.deleteLog(user, onlyLog.getId());

        verify(growthLogRepository).delete(onlyLog);
        verify(streakRepository).delete(streak);
    }
}
