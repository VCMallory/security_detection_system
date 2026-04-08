package com.security.detection.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

public class ModelDtos {

    @Data
    public static class CreateOrUpdate {
        @NotBlank
        private String modelName;
        @NotBlank
        private String versionNo;
        @NotBlank
        private String frameworkType;
        @NotBlank
        private String modelPath;
        private String inputSize;
        private Double thresholdDefault;
        @NotNull
        private Integer isActive;
        private String remark;
    }

    @Data
    public static class CatalogItem {
        private String catalogId;
        private String modelName;
        private String versionNo;
        private String frameworkType;
        private String modelPath;
        private String inputSize;
        private Double thresholdDefault;
        private String remark;
        private String dataset;
        private Boolean supportsImage;
        private Boolean supportsVideo;
        private String sourceUrl;
        private String referenceUrl;
        private List<String> tags;
        private Double map50;
        private Double map5095;
        private List<String> classCodes;
        private Boolean defaultActive;
        private Long importedModelId;
        private Integer importedModelActive;
    }
}
