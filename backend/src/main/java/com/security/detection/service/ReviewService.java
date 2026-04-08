package com.security.detection.service;

import com.security.detection.dto.ReviewDtos;
import com.security.detection.entity.ReviewRecord;
import com.security.detection.repo.ReviewRecordRepository;
import com.security.detection.security.UserPrincipal;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewService {

    private final ReviewRecordRepository repo;

    public ReviewService(ReviewRecordRepository repo) {
        this.repo = repo;
    }

    public ReviewRecord create(ReviewDtos.Create req, UserPrincipal user) {
        ReviewRecord r = new ReviewRecord();
        r.setTaskId(req.getTaskId());
        r.setReviewerId(user.getUserId());
        r.setReviewResult(req.getReviewResult());
        r.setReviewComment(req.getReviewComment());
        r.setCorrectedCategoryId(req.getCorrectedCategoryId());
        r.setProcessedFlag(req.getProcessedFlag());
        if (req.getProcessedFlag() != null && req.getProcessedFlag() == 1) {
            r.setProcessedAt(LocalDateTime.now());
        }
        return repo.save(r);
    }

    public List<ReviewRecord> listByTask(Long taskId) {
        return repo.findByTaskIdOrderByCreatedAtDesc(taskId);
    }

    public List<ReviewRecord> listAll() {
        return repo.findAll();
    }
}
