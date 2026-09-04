package com.onepercent.onepercent_api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
@AllArgsConstructor
public class DashboardResponse {
    private int currentStreak;
    private int longestStreak;
    private double multiplier;
    private int improvedDaysCount;
    private int totalLogs;
    private LocalDate lastLogDate;
    private List<RecentLogResponse> recentLogs;
}
