package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "review_record")
public class ReviewRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="task_id", nullable=false)
    private Long taskId;

    @Column(name="reviewer_id", nullable=false)
    private Long reviewerId;

    @Column(name="review_result", nullable=false, length=30)
    private String reviewResult; // CONFIRMED/FALSE_POSITIVE/MISSED

    @Column(name="review_comment", length=500)
    private String reviewComment;

    @Column(name="corrected_category_id")
    private Long correctedCategoryId;

    @Column(name="processed_flag", nullable=false)
    private Integer processedFlag;

    @Column(name="processed_at")
    private LocalDateTime processedAt;

    @Column(name="created_at", nullable=false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (processedFlag == null) processedFlag = 0;
    }
}
