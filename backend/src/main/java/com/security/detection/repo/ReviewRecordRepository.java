package com.security.detection.repo;

import com.security.detection.entity.ReviewRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRecordRepository extends JpaRepository<ReviewRecord, Long> {
    List<ReviewRecord> findByTaskIdOrderByCreatedAtDesc(Long taskId);
}
