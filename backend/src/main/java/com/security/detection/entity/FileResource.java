package com.security.detection.entity;

import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "file_resource")
public class FileResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="file_name", nullable=false, length=255)
    private String fileName;

    @Column(name="file_type", nullable=false, length=50)
    private String fileType; // image/frame/result_image/export

    @Column(name="file_suffix", length=20)
    private String fileSuffix;

    @Column(name="file_path", nullable=false, length=500)
    private String filePath;

    @Column(name="file_url", length=500)
    private String fileUrl;

    @Column(name="file_size")
    private Long fileSize;

    @Column(length=64)
    private String md5;

    @Column(name="uploaded_by", nullable=false)
    private Long uploadedBy;

    @Column(name="uploaded_at", nullable=false)
    private LocalDateTime uploadedAt;

    @PrePersist
    public void prePersist() {
        if (uploadedAt == null) uploadedAt = LocalDateTime.now();
    }
}
