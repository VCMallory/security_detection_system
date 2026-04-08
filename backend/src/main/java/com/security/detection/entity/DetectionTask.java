package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "detection_task")
public class DetectionTask extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="task_no", nullable=false, unique=true, length=64)
    private String taskNo;

    @Column(name="source_file_id", nullable=false)
    private Long sourceFileId;

    @Column(name="created_by", nullable=false)
    private Long createdBy;

    @Column(name="model_version_id", nullable=false)
    private Long modelVersionId;

    @Column(name="task_type", nullable=false, length=30)
    private String taskType; // IMAGE / VIDEO / FRAME

    @Column(name="batch_no", length=64)
    private String batchNo; // 视频批次号，单图任务可为空

    @Column(name="parent_task_id")
    private Long parentTaskId; // 视频父任务 ID，单图任务为空

    @Column(name="frame_no")
    private Integer frameNo; // 第几帧，图片/视频父任务为空

    @Column(name="frame_time_ms")
    private Integer frameTimeMs; // 帧在原视频中的近似时间点

    @Column(name="confidence_threshold", precision = 5, scale = 4)
    private Double confidenceThreshold;

    @Column(nullable=false, length=30)
    private String status; // PENDING/RUNNING/SUCCESS/FAILED

    @Column(name="total_objects")
    private Integer totalObjects;

    @Column(name="hit_flag", nullable=false)
    private Integer hitFlag; // 1 是 0 否

    @Column(name="start_time")
    private LocalDateTime startTime;

    @Column(name="finish_time")
    private LocalDateTime finishTime;

    @Column(name="cost_ms")
    private Integer costMs;

    @Column(name="error_message", length=500)
    private String errorMessage;
}
