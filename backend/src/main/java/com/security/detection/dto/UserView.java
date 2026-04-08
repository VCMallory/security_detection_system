package com.security.detection.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class UserView {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private Integer status;
    private LocalDateTime lastLoginTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<String> roleCodes;
}
