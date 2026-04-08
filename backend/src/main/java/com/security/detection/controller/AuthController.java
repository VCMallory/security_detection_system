package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.dto.AuthDtos;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import com.security.detection.service.AuditService;
import com.security.detection.service.AuthService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuditService auditService;

    public AuthController(AuthService authService, AuditService auditService) {
        this.authService = authService;
        this.auditService = auditService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.LoginResponse> login(@Valid @RequestBody AuthDtos.LoginRequest req, HttpServletRequest request) {
        AuthDtos.LoginResponse resp = authService.login(req.getUsername(), req.getPassword());
        auditService.log(resp.getUser().getId(), resp.getUser().getUsername(), "LOGIN", "USER",
                resp.getUser().getId(), request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "用户登录");
        return ApiResponse.ok(resp);
    }

    @GetMapping("/profile")
    public ApiResponse<UserPrincipal> profile() {
        return ApiResponse.ok(CurrentUser.get());
    }
}
