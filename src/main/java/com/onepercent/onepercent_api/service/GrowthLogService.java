package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.CreateLogRequest;
import com.onepercent.onepercent_api.dto.response.LogResponse;
import com.onepercent.onepercent_api.dto.response.RecentLogResponse;
import com.onepercent.onepercent_api.entity.Category;
import com.onepercent.onepercent_api.entity.GrowthLog;
import com.onepercent.onepercent_api.entity.Streak;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.exception.ResourceNotFoundException;
import com.onepercent.onepercent_api.repository.CategoryRepository;
import com.onepercent.onepercent_api.repository.GrowthLogRepository;
import com.onepercent.onepercent_api.repository.StreakRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class GrowthLogService {

    private final GrowthLogRepository growthLogRepository;
    private final StreakRepository streakRepository;
    private final CategoryRepository categoryRepository;

    public GrowthLogService(GrowthLogRepository growthLogRepository, StreakRepository streakRepository, CategoryRepository categoryRepository) {
        this.growthLogRepository = growthLogRepository;
        this.streakRepository = streakRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public LogResponse createLog(User user, CreateLogRequest request) {

        Set<UUID> requestedIds = new HashSet<>(request.getCategoryIds());

        List<Category> categories = categoryRepository.findByIdInAndUser(requestedIds, user);

        if (requestedIds.size() != categories.size()) {
            throw new ResourceNotFoundException("One or more categories not found");
        }

        LocalDate today = LocalDate.now();

        Streak streak = streakRepository.findByUser(user).orElse(null);

        // Update the log if it already exists for today's date
        if (growthLogRepository.existsByUserAndDate(user, today)) {

            // Every existing log creates a streak record, so a missing one means corrupted data
            if (streak == null) {
                throw new RuntimeException("Data inconsistency: log exists but no streak record found");
            }

            GrowthLog existingLog = growthLogRepository.findByUserAndDate(user, today).orElseThrow(() -> new ResourceNotFoundException("Growth log not found"));

            boolean wasImprovedToday = existingLog.getImprovedToday();
            boolean isNowImprovedToday = request.isImprovedToday();

            if (!wasImprovedToday && isNowImprovedToday) {
                streak.setMultiplier(streak.getMultiplier() * 1.01);
                streak.setImprovedDaysCount(streak.getImprovedDaysCount() + 1);
            } else if (wasImprovedToday && !isNowImprovedToday) {
                streak.setMultiplier(streak.getMultiplier() / 1.01);
                streak.setImprovedDaysCount(streak.getImprovedDaysCount() - 1);
            }

            streakRepository.save(streak);

            existingLog.setRawText(request.getRawText());
            existingLog.setImprovedToday(request.isImprovedToday());
            existingLog.setCategories(categories);

            GrowthLog saved = growthLogRepository.save(existingLog);


            return new LogResponse(
                    saved.getId(),
                    saved.getRawText(),
                    saved.getDate(),
                    saved.getImprovedToday(),
                    saved.getCategories().stream().map(Category::getName).toList(),
                    streak.getCurrentStreak(),
                    streak.getLongestStreak(),
                    streak.getMultiplier()
            );

        } else {

            // Create a new log

            GrowthLog growthLog = new GrowthLog();
            growthLog.setUser(user);
            growthLog.setDate(today);
            growthLog.setRawText(request.getRawText());
            growthLog.setImprovedToday(request.isImprovedToday());
            growthLog.setCategories(categories);

            GrowthLog saved = growthLogRepository.save(growthLog);

            if (streak == null) {
                Streak newStreak = new Streak();

                newStreak.setUser(user);
                newStreak.setCurrentStreak(1);
                newStreak.setLongestStreak(1);
                newStreak.setLastLogDate(today);

                if (request.isImprovedToday()) {
                    newStreak.setMultiplier(1.01);
                    newStreak.setImprovedDaysCount(1);
                } else {
                    newStreak.setMultiplier(1.0);
                    newStreak.setImprovedDaysCount(0);
                }

                streak = streakRepository.save(newStreak);

            } else {
                LocalDate yesterday = today.minusDays(1);

                if (streak.getLastLogDate() == null || !streak.getLastLogDate().equals(yesterday)) {
                    streak.setCurrentStreak(1);
                } else {
                    streak.setCurrentStreak(streak.getCurrentStreak() + 1);
                }

                if (streak.getCurrentStreak() > streak.getLongestStreak()) {
                    streak.setLongestStreak(streak.getCurrentStreak());
                }

                streak.setLastLogDate(today);

                if (request.isImprovedToday()) {
                    streak.setMultiplier(streak.getMultiplier() * 1.01);
                    streak.setImprovedDaysCount(streak.getImprovedDaysCount() + 1);
                }

                streakRepository.save(streak);

            }

            return new LogResponse(
                    saved.getId(),
                    saved.getRawText(),
                    saved.getDate(),
                    saved.getImprovedToday(),
                    saved.getCategories().stream().map(Category::getName).toList(),
                    streak.getCurrentStreak(),
                    streak.getLongestStreak(),
                    streak.getMultiplier()
            );
        }

    }

    @Transactional
    public List<RecentLogResponse> getLogs(User user) {
        return growthLogRepository.findByUserOrderByDateDesc(user).stream().map(log -> new RecentLogResponse(
                log.getId(),
                log.getRawText(),
                log.getDate(),
                log.getImprovedToday(),
                log.getCategories().stream().map(Category::getName).toList()
        )).toList();
    }

    /**
     * Edits any of the user's logs, including past ones. Because changing a past day's
     * "improved" flag affects the multiplier, the streak is recalculated from the full history.
     */
    @Transactional
    public LogResponse updateLog(User user, UUID logId, CreateLogRequest request) {
        GrowthLog log = growthLogRepository.findByIdAndUser(logId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Growth log not found"));

        Set<UUID> requestedIds = new HashSet<>(request.getCategoryIds());
        List<Category> categories = categoryRepository.findByIdInAndUser(requestedIds, user);
        if (requestedIds.size() != categories.size()) {
            throw new ResourceNotFoundException("One or more categories not found");
        }

        log.setRawText(request.getRawText());
        log.setImprovedToday(request.isImprovedToday());
        log.setCategories(new ArrayList<>(categories));
        GrowthLog saved = growthLogRepository.save(log);

        Streak streak = recalculateStreak(user);

        return new LogResponse(
                saved.getId(),
                saved.getRawText(),
                saved.getDate(),
                saved.getImprovedToday(),
                saved.getCategories().stream().map(Category::getName).toList(),
                streak.getCurrentStreak(),
                streak.getLongestStreak(),
                streak.getMultiplier()
        );
    }

    @Transactional
    public void deleteLog(User user, UUID logId) {
        GrowthLog log = growthLogRepository.findByIdAndUser(logId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Growth log not found"));

        growthLogRepository.delete(log);
        recalculateStreak(user);
    }

    /**
     * Rebuilds the streak record from all of the user's remaining logs.
     * createLog updates the streak incrementally, which is cheap but only works for today's log;
     * edits and deletions of past days can change any part of the history, so they use this instead.
     *
     * @return the updated streak, or null if the user has no logs left
     */
    Streak recalculateStreak(User user) {
        List<GrowthLog> logs = growthLogRepository.findByUserOrderByDateDesc(user);
        Streak streak = streakRepository.findByUser(user).orElse(null);

        if (logs.isEmpty()) {
            if (streak != null) {
                streakRepository.delete(streak);
            }
            return null;
        }

        if (streak == null) {
            streak = new Streak();
            streak.setUser(user);
        }

        // Logs are newest first. Walk backwards in time and measure runs of consecutive days.
        int currentStreak = 0;
        int longestStreak = 0;
        int run = 0;
        boolean inFirstRun = true;
        LocalDate previous = null;
        int improvedDays = 0;

        for (GrowthLog log : logs) {
            LocalDate date = log.getDate();
            if (previous == null || date.equals(previous.minusDays(1))) {
                run++;
            } else {
                inFirstRun = false;
                run = 1;
            }
            if (inFirstRun) {
                currentStreak = run;
            }
            longestStreak = Math.max(longestStreak, run);
            previous = date;

            if (Boolean.TRUE.equals(log.getImprovedToday())) {
                improvedDays++;
            }
        }

        streak.setCurrentStreak(currentStreak);
        streak.setLongestStreak(longestStreak);
        streak.setLastLogDate(logs.get(0).getDate());
        streak.setImprovedDaysCount(improvedDays);
        streak.setMultiplier(Math.pow(1.01, improvedDays));

        return streakRepository.save(streak);
    }
}
