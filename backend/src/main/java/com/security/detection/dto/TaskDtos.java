package com.security.detection.dto;

import lombok.Data;

public class TaskDtos {

    @Data
    public static class DetectResponse {
        private Long taskId;
        private String taskNo;
        private String status;
        private String taskType;
        private Integer totalObjects;
        private Integer hitFlag;
        private Integer costMs;
    }

    @Data
    public static class VideoDetectResponse {
        private Long taskId;
        private String taskNo;
        private String status;
        private String taskType;
        private String batchNo;
        private Integer frameCount;
        private Integer successFrames;
        private Integer failedFrames;
        private Integer hitFrames;
        private Integer totalObjects;
        private Integer costMs;
    }
}
