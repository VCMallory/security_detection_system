package com.security.detection.repo;

import com.security.detection.entity.DetectionTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetectionTaskRepository extends JpaRepository<DetectionTask, Long> {
    Page<DetectionTask> findByCreatedBy(Long createdBy, Pageable pageable);
    Page<DetectionTask> findByStatus(String status, Pageable pageable);

    Page<DetectionTask> findByParentTaskIdIsNull(Pageable pageable);
    Page<DetectionTask> findByCreatedByAndParentTaskIdIsNull(Long createdBy, Pageable pageable);
    List<DetectionTask> findByParentTaskIdOrderByFrameNoAsc(Long parentTaskId);
}
