package com.onepercent.onepercent_api.controller;

import com.onepercent.onepercent_api.dto.request.CreateLogRequest;
import com.onepercent.onepercent_api.dto.response.LogResponse;
import com.onepercent.onepercent_api.dto.response.RecentLogResponse;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.service.GrowthLogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/logs")
public class GrowthLogController {

    private final GrowthLogService growthLogService;

    public GrowthLogController(GrowthLogService growthLogService) {
        this.growthLogService = growthLogService;
    }

    @PostMapping
    public ResponseEntity<LogResponse> create(@AuthenticationPrincipal User user, @Valid @RequestBody CreateLogRequest request) {
        LogResponse response = growthLogService.createLog(user, request);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping
    public ResponseEntity<List<RecentLogResponse>> getLogs(@AuthenticationPrincipal User user) {
        List<RecentLogResponse> logs = growthLogService.getLogs(user);
        return ResponseEntity.ok(logs);
    }
}
