package com.security.detection.security;

import com.security.detection.entity.SysRole;
import com.security.detection.entity.SysUser;
import com.security.detection.entity.SysUserRole;
import com.security.detection.repo.SysRoleRepository;
import com.security.detection.repo.SysUserRepository;
import com.security.detection.repo.SysUserRoleRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PrincipalService implements UserDetailsService {

    private final SysUserRepository userRepo;
    private final SysUserRoleRepository userRoleRepo;
    private final SysRoleRepository roleRepo;

    public PrincipalService(SysUserRepository userRepo, SysUserRoleRepository userRoleRepo, SysRoleRepository roleRepo) {
        this.userRepo = userRepo;
        this.userRoleRepo = userRoleRepo;
        this.roleRepo = roleRepo;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userRepo.findByUsernameAndDeletedFlag(username, 0)
                .orElseThrow(() -> new UsernameNotFoundException("user not found"));
        List<SysUserRole> urs = userRoleRepo.findByUserId(user.getId());
        List<String> roleCodes = urs.stream()
                .map(ur -> roleRepo.findById(ur.getRoleId()).orElse(null))
                .filter(r -> r != null && r.getStatus() == 1)
                .map(SysRole::getRoleCode)
                .distinct()
                .collect(Collectors.toList());

        return new UserPrincipal(
                user.getId(),
                user.getUsername(),
                user.getPassword(),
                user.getStatus() == 1,
                roleCodes.stream().map(rc -> new SimpleGrantedAuthority("ROLE_" + rc)).collect(Collectors.toList())
        );
    }
}
