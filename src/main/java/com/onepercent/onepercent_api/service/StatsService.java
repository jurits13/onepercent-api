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

    private static final int RECENT_LOG_LIMIT = 7;

    private final GrowthLogRepository growthLogRepository;
    private final StreakRepository streakRepository;

    public StatsService(GrowthLogRepository growthLogRepository, StreakRepository streakRepository) {
        this.growthLogRepository = growthLogRepository;
        this.streakRepository = streakRepository;
    }

    @Transactional
    public DashboardResponse getDashboard(User user) {

        LocalDate yesterday = LocalDate.now().minusDays(1);

        // A user without a streak record has never logged anything
        Streak streak = streakRepository.findByUser(user).orElse(null);

        if (streak == null) {
            return new DashboardResponse(0, 0, 1.0,0, 0, null, List.of());
        }

        // The streak stays alive if the last log was today or yesterday; otherwise it is broken
        LocalDate lastLogDate = streak.getLastLogDate();
        if (lastLogDate != null && lastLogDate.isBefore(yesterday)) {
            streak.setCurrentStreak(0);
            streakRepository.save(streak);
        }

        // The dashboard shows the last week of logs; the full history is available at GET /api/logs
        List<GrowthLog> recentLogs = growthLogRepository.findByUserOrderByDateDesc(user).stream().limit(7).toList();

        long logCount = growthLogRepository.countByUser(user);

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
