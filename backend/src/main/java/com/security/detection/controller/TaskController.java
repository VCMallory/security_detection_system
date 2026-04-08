package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.dto.TaskDtos;
import com.security.detection.entity.DetectionResult;
import com.security.detection.entity.DetectionTask;
import com.security.detection.entity.FileResource;
import com.security.detection.entity.VideoFrame;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import com.security.detection.service.AuditService;
import com.security.detection.service.TaskService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.*;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;
    private final com.security.detection.repo.DetectionTaskRepository taskRepo;
    private final AuditService auditService;

    public TaskController(TaskService taskService,
                          com.security.detection.repo.DetectionTaskRepository taskRepo,
                          AuditService auditService) {
        this.taskService = taskService;
        this.taskRepo = taskRepo;
        this.auditService = auditService;
    }

    @PostMapping("/detect")
    public ApiResponse<TaskDtos.DetectResponse> detect(@RequestParam("file") MultipartFile file,
                                                       @RequestParam(value = "threshold", required = false) Double threshold,
                                                       @RequestParam(value = "modelVersionId", required = false) Long modelVersionId,
                                                       HttpServletRequest request) throws Exception {
        UserPrincipal cu = CurrentUser.get();
        TaskDtos.DetectResponse resp = taskService.detect(file, threshold, modelVersionId, cu);
        auditService.log(cu.getUserId(), cu.getUsername(), "DETECT_IMAGE", "TASK", resp.getTaskId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "创建图片检测任务 " + resp.getTaskNo());
        return ApiResponse.ok(resp);
    }

    @PostMapping("/detect-video")
    public ApiResponse<TaskDtos.VideoDetectResponse> detectVideo(@RequestParam("file") MultipartFile file,
                                                                 @RequestParam(value = "threshold", required = false) Double threshold,
                                                                 @RequestParam(value = "modelVersionId", required = false) Long modelVersionId,
                                                                 @RequestParam(value = "frameIntervalSeconds", defaultValue = "1") Integer frameIntervalSeconds,
                                                                 @RequestParam(value = "maxFrames", defaultValue = "12") Integer maxFrames,
                                                                 HttpServletRequest request) throws Exception {
        UserPrincipal cu = CurrentUser.get();
        TaskDtos.VideoDetectResponse resp = taskService.detectVideo(file, threshold, modelVersionId, frameIntervalSeconds, maxFrames, cu);
        auditService.log(cu.getUserId(), cu.getUsername(), "DETECT_VIDEO", "TASK", resp.getTaskId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "创建视频抽帧检测任务 " + resp.getTaskNo() + " 批次 " + resp.getBatchNo());
        return ApiResponse.ok(resp);
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(value = "page", defaultValue = "1") int page,
                                                 @RequestParam(value = "size", defaultValue = "10") int size,
                                                 @RequestParam(value = "mine", defaultValue = "1") int mine,
                                                 @RequestParam(value = "rootOnly", defaultValue = "1") int rootOnly) {
        UserPrincipal cu = CurrentUser.get();
        PageRequest pr = PageRequest.of(Math.max(0, page - 1), Math.min(100, size), Sort.by(Sort.Direction.DESC, "createdAt"));

        boolean admin = cu.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        Page<DetectionTask> p;
        if (mine == 1 && !admin) {
            p = rootOnly == 1 ? taskRepo.findByCreatedByAndParentTaskIdIsNull(cu.getUserId(), pr) : taskRepo.findByCreatedBy(cu.getUserId(), pr);
        } else {
            p = rootOnly == 1 ? taskRepo.findByParentTaskIdIsNull(pr) : taskRepo.findAll(pr);
        }

        Map<String, Object> m = new HashMap<String, Object>();
        m.put("total", p.getTotalElements());
        m.put("records", p.getContent());
        return ApiResponse.ok(m);
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        DetectionTask task = taskService.getTask(id).orElseThrow(() -> new IllegalArgumentException("任务不存在"));
        List<DetectionResult> results = taskService.getResults(id);

        Map<String, Object> m = new HashMap<String, Object>();
        m.put("task", task);
        m.put("results", results);

        taskService.getFileResource(task.getSourceFileId()).ifPresent(fr -> m.put("source_file", fr));
        taskService.getResultImage(id).ifPresent(fr -> m.put("result_image", fr));

        if ("VIDEO".equalsIgnoreCase(task.getTaskType())) {
            List<VideoFrame> frames = taskService.getVideoFrames(task.getId());
            List<DetectionTask> childTasks = taskService.getChildTasks(task.getId());
            Map<Long, DetectionTask> childMap = new HashMap<Long, DetectionTask>();
            for (DetectionTask child : childTasks) childMap.put(child.getId(), child);

            List<Map<String, Object>> frameItems = new ArrayList<Map<String, Object>>();
            int successFrames = 0;
            int failedFrames = 0;
            int hitFrames = 0;
            for (VideoFrame frame : frames) {
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("frame", frame);
                DetectionTask child = childMap.get(frame.getChildTaskId());
                item.put("task", child);
                Optional<FileResource> frameFile = taskService.getFileResource(frame.getFrameFileId());
                if (frameFile.isPresent()) item.put("frame_file", frameFile.get());
                if (child != null) {
                    Optional<FileResource> resultImage = taskService.getResultImage(child.getId());
                    if (resultImage.isPresent()) item.put("result_image", resultImage.get());
                    List<DetectionResult> childResults = taskService.getResults(child.getId());
                    item.put("results", childResults);
                    if ("SUCCESS".equalsIgnoreCase(child.getStatus())) successFrames++;
                    if ("FAILED".equalsIgnoreCase(child.getStatus())) failedFrames++;
                    if (child.getHitFlag() != null && child.getHitFlag() == 1) hitFrames++;
                }
                frameItems.add(item);
            }
            Map<String, Object> summary = new LinkedHashMap<String, Object>();
            summary.put("totalFrames", frames.size());
            summary.put("successFrames", successFrames);
            summary.put("failedFrames", failedFrames);
            summary.put("hitFrames", hitFrames);
            m.put("frames", frameItems);
            m.put("children", childTasks);
            m.put("video_summary", summary);
        }

        return ApiResponse.ok(m);
    }
}
