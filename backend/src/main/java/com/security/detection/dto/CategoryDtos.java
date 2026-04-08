package com.security.detection.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public class CategoryDtos {

    @Data
    public static class CreateOrUpdate {
        @NotBlank
        private String categoryCode;
        @NotBlank
        private String categoryName;
        @NotNull
        private Integer riskLevel;
        private String description;
        @NotNull
        private Integer status;
        private Integer sortNo;
    }
}
