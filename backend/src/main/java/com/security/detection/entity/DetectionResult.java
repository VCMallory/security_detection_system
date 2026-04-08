package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "detection_result")
public class DetectionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="task_id", nullable=false)
    private Long taskId;

    @Column(name="category_id", nullable=false)
    private Long categoryId;

    @Column(name="result_index", nullable=false)
    private Integer resultIndex;

    @Column(name="label_name", nullable=false, length=100)
    private String labelName;

    @Column(name="confidence_score", nullable=false, precision = 6, scale = 4)
    private Double confidenceScore;

    @Column(name="bbox_xmin", nullable=false)
    private Integer bboxXmin;

    @Column(name="bbox_ymin", nullable=false)
    private Integer bboxYmin;

    @Column(name="bbox_xmax", nullable=false)
    private Integer bboxXmax;

    @Column(name="bbox_ymax", nullable=false)
    private Integer bboxYmax;

    @Column(name="result_image_id")
    private Long resultImageId;

    @Column(name="created_at", nullable=false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
