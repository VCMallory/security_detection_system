package com.security.detection.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public class ReviewDtos {
    @Data
    public static class Create {
        @NotNull
        private Long taskId;
        @NotBlank
        private String reviewResult; // CONFIRMED/FALSE_POSITIVE/MISSED
        private String reviewComment;
        private Long correctedCategoryId;
        @NotNull
        private Integer processedFlag;
    }
}
