package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;

@Data
@Entity
@Table(name = "dangerous_item_category")
public class DangerousItemCategory extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="category_code", nullable=false, unique=true, length=50)
    private String categoryCode;

    @Column(name="category_name", nullable=false, length=100)
    private String categoryName;

    @Column(name="risk_level", nullable=false)
    private Integer riskLevel; // 1-5

    @Column(length=255)
    private String description;

    @Column(nullable=false)
    private Integer status; // 1 启用 0 禁用

    @Column(name="sort_no")
    private Integer sortNo;
}
