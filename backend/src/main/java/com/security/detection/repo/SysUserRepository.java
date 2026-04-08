package com.security.detection.repo;

import com.security.detection.entity.SysUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysUserRepository extends JpaRepository<SysUser, Long> {
    Optional<SysUser> findByUsernameAndDeletedFlag(String username, Integer deletedFlag);
    boolean existsByUsername(String username);
}
