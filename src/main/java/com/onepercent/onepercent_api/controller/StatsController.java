package com.onepercent.onepercent_api.controller;

import com.onepercent.onepercent_api.dto.response.DashboardResponse;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.service.StatsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(@AuthenticationPrincipal User user) {
        DashboardResponse response = statsService.getDashboard(user);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
