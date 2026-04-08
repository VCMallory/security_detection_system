package com.security.detection.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.util.List;

public class AuthDtos {

    @Data
    public static class LoginRequest {
        @NotBlank
        private String username;
        @NotBlank
        private String password;
    }

    @Data
    public static class LoginResponse {
        private String token;
        private UserProfile user;
        private List<String> roles;
    }

    @Data
    public static class UserProfile {
        private Long id;
        private String username;
        private String realName;
        private Integer status;
    }
}
