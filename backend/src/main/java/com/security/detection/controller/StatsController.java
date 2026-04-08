package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.service.StatsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService service;

    public StatsController(StatsService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> dashboard() {
        return ApiResponse.ok(service.dashboard());
    }

    @GetMapping("/pr")
    public ApiResponse<Map<String, Object>> pr() {
        return ApiResponse.ok(service.prSummary());
    }

    @GetMapping("/confusion")
    public ApiResponse<List<Map<String, Object>>> confusion(@RequestParam(value = "limit", defaultValue = "50") int limit) {
        return ApiResponse.ok(service.confusionPairs(limit));
    }
}
