package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.entity.AuditLog;
import com.security.detection.repo.AuditLogRepository;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/audits")
public class AuditController {

    private final AuditLogRepository repo;

    public AuditController(AuditLogRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> list(@RequestParam(value="page", defaultValue="1") int page,
                                                 @RequestParam(value="size", defaultValue="10") int size,
                                                 @RequestParam(value="mine", defaultValue="0") int mine) {
        UserPrincipal cu = CurrentUser.get();
        PageRequest pr = PageRequest.of(Math.max(0, page - 1), Math.min(100, size), Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<AuditLog> p = (mine == 1) ? repo.findByOperatorId(cu.getUserId(), pr) : repo.findAll(pr);

        Map<String, Object> m = new HashMap<>();
        m.put("total", p.getTotalElements());
        m.put("records", p.getContent());
        return ApiResponse.ok(m);
    }
}
