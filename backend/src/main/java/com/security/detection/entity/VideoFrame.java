package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;

@Data
@Entity
@Table(name = "video_frame")
public class VideoFrame extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_no", nullable = false, length = 64)
    private String batchNo;

    @Column(name = "video_file_id", nullable = false)
    private Long videoFileId;

    @Column(name = "frame_file_id", nullable = false)
    private Long frameFileId;

    @Column(name = "parent_task_id", nullable = false)
    private Long parentTaskId;

    @Column(name = "child_task_id")
    private Long childTaskId;

    @Column(name = "frame_no", nullable = false)
    private Integer frameNo;

    @Column(name = "frame_time_ms", nullable = false)
    private Integer frameTimeMs;

    @Column(name = "status", nullable = false, length = 30)
    private String status; // EXTRACTED/DETECTED/FAILED
}
