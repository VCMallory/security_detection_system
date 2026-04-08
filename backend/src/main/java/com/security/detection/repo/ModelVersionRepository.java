package com.security.detection.repo;

import com.security.detection.entity.ModelVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ModelVersionRepository extends JpaRepository<ModelVersion, Long> {
    Optional<ModelVersion> findByIsActive(Integer isActive);
    Optional<ModelVersion> findByModelNameAndVersionNo(String modelName, String versionNo);
}
