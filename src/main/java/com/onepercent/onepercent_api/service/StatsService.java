package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.response.DashboardResponse;
import com.onepercent.onepercent_api.dto.response.RecentLogResponse;
import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.entity.Streak;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.repository.GrowthLogRepository;
import com.onepercent.onepercent_api.repository.StreakRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class StatsService {

    private final GrowthLogRepository growthLogRepository;
    private final StreakRepository streakRepository;

    public StatsService(GrowthLogRepository growthLogRepository, StreakRepository streakRepository) {
        this.growthLogRepository = growthLogRepository;
        this.streakRepository = streakRepository;
    }

    @Transactional
    public DashboardResponse getDashboard(User user) {

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);

        // step 1: fetch the streak. If streak is optional.empty then return a default empty dashboard.

        Streak streak = streakRepository.findByUser(user).orElse(null);

        if (streak == null) {
            return new DashboardResponse(0, 0, 1.0,0, 0, null, List.of());
        }

        // step 2: Check if the last log date was yesterday (or today?). if not, reset the current streak to 0
        LocalDate lastLogDate = streak.getLastLogDate();
        if (lastLogDate != null && lastLogDate.isBefore(yesterday)) {
            streak.setCurrentStreak(0);
            streakRepository.save(streak);
        }

        // step 3: fetch recent logs (last 7? last 5? all previous logs?)
        List<GrowthLog> recentLogs = growthLogRepository.findByUserOrderByDateDesc(user).stream().limit(7).toList();

        // step 4: fetch ammount of all logs
        long logCount = growthLogRepository.countByUser(user);

        // step 5: build and return
        List<RecentLogResponse> recentLogResponses = recentLogs.stream()
                .map(log -> new RecentLogResponse(
                        log.getId(),
                        log.getRawText(),
                        log.getDate(),
                        log.getImprovedToday(),
                        log.getCategories().stream().map(Category::getName).toList()
                ))
                .toList();

        return new DashboardResponse(
                streak.getCurrentStreak(),
                streak.getLongestStreak(),
                streak.getMultiplier(),
                streak.getImprovedDaysCount(),
                (int) logCount,
                streak.getLastLogDate(),
                recentLogResponses
        );

    }
}
