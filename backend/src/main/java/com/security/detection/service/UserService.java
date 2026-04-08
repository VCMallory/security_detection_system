package com.security.detection.service;

import com.security.detection.dto.UserDtos;
import com.security.detection.dto.UserView;
import com.security.detection.entity.SysRole;
import com.security.detection.entity.SysUser;
import com.security.detection.entity.SysUserRole;
import com.security.detection.repo.SysRoleRepository;
import com.security.detection.repo.SysUserRepository;
import com.security.detection.repo.SysUserRoleRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final SysUserRepository userRepo;
    private final SysRoleRepository roleRepo;
    private final SysUserRoleRepository userRoleRepo;
    private final BCryptPasswordEncoder encoder;

    public UserService(SysUserRepository userRepo, SysRoleRepository roleRepo,
                       SysUserRoleRepository userRoleRepo, BCryptPasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.userRoleRepo = userRoleRepo;
        this.encoder = encoder;
    }

    public List<UserView> listAll() {
        
        List<SysUser> users = userRepo.findAll().stream().filter(u -> u.getDeletedFlag() == 0).collect(Collectors.toList());
        return users.stream().map(u -> {
            UserView v = new UserView();
            v.setId(u.getId());
            v.setUsername(u.getUsername());
            v.setRealName(u.getRealName());
            v.setPhone(u.getPhone());
            v.setEmail(u.getEmail());
            v.setStatus(u.getStatus());
            v.setLastLoginTime(u.getLastLoginTime());
            v.setCreatedAt(u.getCreatedAt());
            v.setUpdatedAt(u.getUpdatedAt());
            List<String> roles = userRoleRepo.findByUserId(u.getId()).stream()
                    .map(ur -> roleRepo.findById(ur.getRoleId()).orElse(null))
                    .filter(r -> r != null && r.getStatus() == 1)
                    .map(SysRole::getRoleCode)
                    .distinct()
                    .collect(Collectors.toList());
            v.setRoleCodes(roles);
            return v;
        }).collect(Collectors.toList());

    }

    @Transactional
    public SysUser create(UserDtos.CreateOrUpdate req) {
        if (userRepo.existsByUsername(req.getUsername())) {
            throw new IllegalArgumentException("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPassword(encoder.encode(req.getPassword() == null || req.getPassword().isEmpty() ? "123456" : req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setStatus(req.getStatus());
        user.setDeletedFlag(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        user = userRepo.save(user);

        assignRoles(user.getId(), req.getRoleCodes());
        return user;
    }

    @Transactional
    public SysUser update(Long id, UserDtos.CreateOrUpdate req) {
        SysUser user = userRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setStatus(req.getStatus());
        if (req.getPassword() != null && !req.getPassword().isEmpty()) {
            user.setPassword(encoder.encode(req.getPassword()));
        }
        user = userRepo.save(user);
        assignRoles(user.getId(), req.getRoleCodes());
        return user;
    }

    @Transactional
    public void delete(Long id) {
        SysUser user = userRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setDeletedFlag(1);
        userRepo.save(user);
        userRoleRepo.deleteByUserId(id);
    }

    private void assignRoles(Long userId, List<String> roleCodes) {
        userRoleRepo.deleteByUserId(userId);
        if (roleCodes == null || roleCodes.isEmpty()) return;

        for (String rc : roleCodes) {
            SysRole role = roleRepo.findByRoleCode(rc)
                    .orElseThrow(() -> new IllegalArgumentException("无效角色: " + rc));
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(role.getId());
            ur.setCreatedAt(LocalDateTime.now());
            userRoleRepo.save(ur);
        }
    }
}
