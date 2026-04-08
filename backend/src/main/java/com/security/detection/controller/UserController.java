package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.dto.UserDtos;
import com.security.detection.dto.UserView;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import com.security.detection.service.AuditService;
import com.security.detection.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.security.detection.entity.SysUser;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuditService auditService;

    public UserController(UserService userService, AuditService auditService) {
        this.userService = userService;
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<UserView>> list() {
        return ApiResponse.ok(userService.listAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SysUser> create(@Valid @RequestBody UserDtos.CreateOrUpdate req, HttpServletRequest request) {
        SysUser u = userService.create(req);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "CREATE_USER", "USER", u.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "创建用户 " + u.getUsername());
        return ApiResponse.ok(u);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SysUser> update(@PathVariable Long id, @Valid @RequestBody UserDtos.CreateOrUpdate req, HttpServletRequest request) {
        SysUser u = userService.update(id, req);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "UPDATE_USER", "USER", u.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "更新用户 " + u.getUsername());
        return ApiResponse.ok(u);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> delete(@PathVariable Long id, HttpServletRequest request) {
        userService.delete(id);
        UserPrincipal cu = CurrentUser.get();
        auditService.log(cu.getUserId(), cu.getUsername(), "DELETE_USER", "USER", id,
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "删除用户 id=" + id);
        return ApiResponse.ok("deleted", null);
    }
}
