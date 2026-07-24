package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.CreateLogRequest;
import com.onepercent.onepercent_api.dto.response.LogResponse;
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
import java.util.List;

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

        List<Category> categories = categoryRepository.findByIdIn(request.getCategoryIds());

        LocalDate today = LocalDate.now();

        Streak streak = streakRepository.findByUser(user).orElse(null);

        // Update the log if it already exists for todays date
        if (growthLogRepository.existsByUserAndDate(user, today)) {

            // defensive programming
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

        // step 1.5: lookup categories. but we dont have repository for categories... what do we do then?

        // step 2: if it exists then it should be updated, streak and multiplier remain untouched. if it does exist then proceed

        // step 3: if it does not exist then proceed.

        // step 4: check if there was a log yesterday. if there was, add 1 to current streak. update the longest streak if current > longest.

        // step 5: if there wasn't a log yesterday, then current streak gets reset back to 1. But if a user hast logged for couple of days then the app would still display users latest streak and it wouldnt say that he lost it or taht streak is now at zero... hm...

        // step 6: update multiplier by multiplying it by 1.01 if today was improvedToday == true.

        // step 7: build a response

    }
}
