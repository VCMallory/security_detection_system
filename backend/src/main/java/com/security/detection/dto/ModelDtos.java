package com.security.detection.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public class ModelDtos {

    @Data
    public static class CreateOrUpdate {
        @NotBlank
        private String modelName;
        @NotBlank
        private String versionNo;
        @NotBlank
        private String frameworkType; // onnx / python_service
        @NotBlank
        private String modelPath;
        private String inputSize;
        private Double thresholdDefault;
        @NotNull
        private Integer isActive;
        private String remark;
    }
}
