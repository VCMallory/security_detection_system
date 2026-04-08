package com.security.detection.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

public class UserDtos {

    @Data
    public static class CreateOrUpdate {
        @NotBlank
        private String username;
        private String password; // 创建时可空 -> 默认 123456
        private String realName;
        private String phone;
        private String email;
        @NotNull
        private Integer status; // 1/0
        private List<String> roleCodes; // ADMIN / INSPECTOR
    }
}
