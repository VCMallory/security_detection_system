package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="operator_id")
    private Long operatorId;

    @Column(name="operator_name", length=100)
    private String operatorName;

    @Column(name="operation_type", nullable=false, length=50)
    private String operationType;

    @Column(name="biz_type", length=50)
    private String bizType;

    @Column(name="biz_id")
    private Long bizId;

    @Column(name="request_uri", length=255)
    private String requestUri;

    @Column(name="ip_address", length=50)
    private String ipAddress;

    @Column(name="operation_result", nullable=false, length=20)
    private String operationResult;

    @Column(name="detail", length=1000)
    private String detail;

    @Column(name="created_at", nullable=false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
