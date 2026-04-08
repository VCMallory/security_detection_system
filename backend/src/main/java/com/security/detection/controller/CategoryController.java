package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.dto.CategoryDtos;
import com.security.detection.entity.DangerousItemCategory;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import com.security.detection.service.AuditService;
import com.security.detection.service.CategoryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService service;
    private final AuditService auditService;

    public CategoryController(CategoryService service, AuditService auditService) {
        this.service = service;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<DangerousItemCategory>> list() {
        return ApiResponse.ok(service.list());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DangerousItemCategory> create(@Valid @RequestBody CategoryDtos.CreateOrUpdate req, HttpServletRequest request) {
        DangerousItemCategory c = service.create(req);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "CREATE_CATEGORY", "CATEGORY", c.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "创建类别 " + c.getCategoryCode());
        return ApiResponse.ok(c);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DangerousItemCategory> update(@PathVariable Long id, @Valid @RequestBody CategoryDtos.CreateOrUpdate req, HttpServletRequest request) {
        DangerousItemCategory c = service.update(id, req);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "UPDATE_CATEGORY", "CATEGORY", c.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "更新类别 " + c.getCategoryCode());
        return ApiResponse.ok(c);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> delete(@PathVariable Long id, HttpServletRequest request) {
        service.delete(id);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "DELETE_CATEGORY", "CATEGORY", id,
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "删除类别 id=" + id);
        return ApiResponse.ok("deleted", null);
    }
}
