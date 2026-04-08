package com.security.detection.service;

import com.security.detection.dto.AuthDtos;
import com.security.detection.entity.SysRole;
import com.security.detection.entity.SysUser;
import com.security.detection.entity.SysUserRole;
import com.security.detection.repo.SysRoleRepository;
import com.security.detection.repo.SysUserRepository;
import com.security.detection.repo.SysUserRoleRepository;
import com.security.detection.security.JwtUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final SysUserRepository userRepo;
    private final SysUserRoleRepository userRoleRepo;
    private final SysRoleRepository roleRepo;
    private final PasswordService passwordService;
    private final JwtUtil jwtUtil;

    public AuthService(SysUserRepository userRepo, SysUserRoleRepository userRoleRepo,
                       SysRoleRepository roleRepo, PasswordService passwordService, JwtUtil jwtUtil) {
        this.userRepo = userRepo;
        this.userRoleRepo = userRoleRepo;
        this.roleRepo = roleRepo;
        this.passwordService = passwordService;
        this.jwtUtil = jwtUtil;
    }

    public AuthDtos.LoginResponse login(String username, String password) {
        SysUser user = userRepo.findByUsernameAndDeletedFlag(username, 0)
                .orElseThrow(() -> new IllegalArgumentException("用户名或密码错误"));
        if (user.getStatus() != 1) throw new IllegalStateException("账号已禁用");
        if (!passwordService.matches(password, user.getPassword())) throw new IllegalArgumentException("用户名或密码错误");

        // 若初始化为明文密码，则首次登录自动升级为 BCrypt
        if (!passwordService.isBcrypt(user.getPassword())) {
            user.setPassword(passwordService.encode(password));
        }

        user.setLastLoginTime(LocalDateTime.now());
        userRepo.save(user);

        List<String> roleCodes = userRoleRepo.findByUserId(user.getId()).stream()
                .map(ur -> roleRepo.findById(ur.getRoleId()).orElse(null))
                .filter(r -> r != null && r.getStatus() == 1)
                .map(SysRole::getRoleCode)
                .distinct()
                .collect(Collectors.toList());

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), roleCodes);

        AuthDtos.UserProfile profile = new AuthDtos.UserProfile();
        profile.setId(user.getId());
        profile.setUsername(user.getUsername());
        profile.setRealName(user.getRealName());
        profile.setStatus(user.getStatus());

        AuthDtos.LoginResponse resp = new AuthDtos.LoginResponse();
        resp.setToken(token);
        resp.setUser(profile);
        resp.setRoles(roleCodes);
        return resp;
    }
}
