package com.security.detection.repo;

import com.security.detection.entity.DetectionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DetectionResultRepository extends JpaRepository<DetectionResult, Long> {
    List<DetectionResult> findByTaskIdOrderByResultIndexAsc(Long taskId);
    Optional<DetectionResult> findFirstByTaskIdOrderByResultIndexAsc(Long taskId);
}
