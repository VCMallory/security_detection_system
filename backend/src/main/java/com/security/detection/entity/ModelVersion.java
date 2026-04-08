package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;

@Data
@Entity
@Table(name = "model_version")
public class ModelVersion extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="model_name", nullable=false, length=100)
    private String modelName;

    @Column(name="version_no", nullable=false, length=50)
    private String versionNo;

    @Column(name="framework_type", nullable=false, length=50)
    private String frameworkType; // onnx / python_service

    @Column(name="model_path", nullable=false, length=500)
    private String modelPath;

    @Column(name="input_size", length=50)
    private String inputSize;

    @Column(name="threshold_default", precision = 5, scale = 4)
    private Double thresholdDefault;

    @Column(name="is_active", nullable=false)
    private Integer isActive; // 1 是 0 否

    @Column(length=255)
    private String remark;
}
