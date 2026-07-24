package com.onepercent.onepercent_api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class LogResponse {

    private UUID id;
    private String rawText;
    private LocalDate date;
    private boolean improvedToday;
    private List<String> categories;
    private int currentStreak;
    private int longestStreak;
    private double multiplier;
}
