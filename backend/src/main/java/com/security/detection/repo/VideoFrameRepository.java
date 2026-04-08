package com.security.detection.repo;

import com.security.detection.entity.VideoFrame;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VideoFrameRepository extends JpaRepository<VideoFrame, Long> {
    List<VideoFrame> findByParentTaskIdOrderByFrameNoAsc(Long parentTaskId);
}
