package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.dto.ReviewDtos;
import com.security.detection.entity.ReviewRecord;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import com.security.detection.service.AuditService;
import com.security.detection.service.ReviewService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService service;
    private final AuditService auditService;

    public ReviewController(ReviewService service, AuditService auditService) {
        this.service = service;
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('INSPECTOR')")
    public ApiResponse<List<ReviewRecord>> list(@RequestParam(value = "taskId", required = false) Long taskId) {
        if (taskId != null) {
            return ApiResponse.ok(service.listByTask(taskId));
        }
        return ApiResponse.ok(service.listAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('INSPECTOR')")
    public ApiResponse<ReviewRecord> create(@Valid @RequestBody ReviewDtos.Create req, HttpServletRequest request) {
        UserPrincipal cu = CurrentUser.get();
        ReviewRecord r = service.create(req, cu);
        auditService.log(cu.getUserId(), cu.getUsername(), "REVIEW", "TASK", req.getTaskId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "复核任务 " + req.getTaskId());
        return ApiResponse.ok(r);
    }
}
