package com.security.detection.service;

import com.security.detection.dto.TaskDtos;
import com.security.detection.entity.DangerousItemCategory;
import com.security.detection.entity.DetectionResult;
import com.security.detection.entity.DetectionTask;
import com.security.detection.entity.FileResource;
import com.security.detection.entity.ModelVersion;
import com.security.detection.entity.VideoFrame;
import com.security.detection.repo.DangerousItemCategoryRepository;
import com.security.detection.repo.DetectionResultRepository;
import com.security.detection.repo.DetectionTaskRepository;
import com.security.detection.repo.FileResourceRepository;
import com.security.detection.repo.ModelVersionRepository;
import com.security.detection.repo.VideoFrameRepository;
import com.security.detection.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class TaskService {

    private static final Map<String, String> LABEL_ALIASES = createLabelAliases();

    private final DetectionTaskRepository taskRepo;
    private final DetectionResultRepository resultRepo;
    private final DangerousItemCategoryRepository categoryRepo;
    private final ModelVersionRepository modelRepo;
    private final FileResourceRepository fileRepo;
    private final VideoFrameRepository videoFrameRepo;
    private final FileStorageService fileStorageService;
    private final InferenceClient inferenceClient;
    private final VideoFrameExtractionService videoFrameExtractionService;

    public TaskService(DetectionTaskRepository taskRepo,
                       DetectionResultRepository resultRepo,
                       DangerousItemCategoryRepository categoryRepo,
                       ModelVersionRepository modelRepo,
                       FileResourceRepository fileRepo,
                       VideoFrameRepository videoFrameRepo,
                       FileStorageService fileStorageService,
                       InferenceClient inferenceClient,
                       VideoFrameExtractionService videoFrameExtractionService) {
        this.taskRepo = taskRepo;
        this.resultRepo = resultRepo;
        this.categoryRepo = categoryRepo;
        this.modelRepo = modelRepo;
        this.fileRepo = fileRepo;
        this.videoFrameRepo = videoFrameRepo;
        this.fileStorageService = fileStorageService;
        this.inferenceClient = inferenceClient;
        this.videoFrameExtractionService = videoFrameExtractionService;
    }

    @Transactional
    public TaskDtos.DetectResponse detect(MultipartFile file, Double threshold, Long modelVersionId, UserPrincipal user) throws Exception {
        FileResource source = fileStorageService.saveUpload(file, "image", "images", user.getUserId());
        ModelVersion model = resolveModel(modelVersionId);
        Double th = resolveThreshold(threshold, model);

        DetectionTask task = new DetectionTask();
        task.setTaskNo(genTaskNo("IMG"));
        task.setSourceFileId(source.getId());
        task.setCreatedBy(user.getUserId());
        task.setModelVersionId(model.getId());
        task.setTaskType("IMAGE");
        task.setConfidenceThreshold(th);
        task.setStatus("PENDING");
        task.setHitFlag(0);
        task = taskRepo.save(task);

        runDetectionTask(task, source, model, th, user.getUserId());
        return toDetectResponse(task);
    }

    @Transactional
    public TaskDtos.VideoDetectResponse detectVideo(MultipartFile file,
                                                    Double threshold,
                                                    Long modelVersionId,
                                                    Integer frameIntervalSeconds,
                                                    Integer maxFrames,
                                                    UserPrincipal user) throws Exception {
        FileResource video = fileStorageService.saveUpload(file, "video", "videos", user.getUserId());
        ModelVersion model = resolveModel(modelVersionId);
        Double th = resolveThreshold(threshold, model);
        String batchNo = genBatchNo();

        DetectionTask parent = new DetectionTask();
        parent.setTaskNo(genTaskNo("VID"));
        parent.setSourceFileId(video.getId());
        parent.setCreatedBy(user.getUserId());
        parent.setModelVersionId(model.getId());
        parent.setTaskType("VIDEO");
        parent.setBatchNo(batchNo);
        parent.setConfidenceThreshold(th);
        parent.setStatus("PENDING");
        parent.setHitFlag(0);
        parent.setTotalObjects(0);
        parent = taskRepo.save(parent);

        LocalDateTime parentStart = LocalDateTime.now();
        parent.setStartTime(parentStart);
        parent.setStatus("RUNNING");
        taskRepo.save(parent);

        int successFrames = 0;
        int failedFrames = 0;
        int hitFrames = 0;
        int totalObjects = 0;

        try {
            List<VideoFrameExtractionService.ExtractedFrame> frames = videoFrameExtractionService.extractFrames(
                    fileStorageService.getFile(video), batchNo, frameIntervalSeconds, maxFrames);

            for (VideoFrameExtractionService.ExtractedFrame extracted : frames) {
                FileResource frameFile = fileStorageService.registerExistingFile(
                        extracted.getFile(), extracted.getFile().getName(), "frame", user.getUserId());

                DetectionTask child = new DetectionTask();
                child.setTaskNo(genTaskNo("FRM"));
                child.setSourceFileId(frameFile.getId());
                child.setCreatedBy(user.getUserId());
                child.setModelVersionId(model.getId());
                child.setTaskType("FRAME");
                child.setBatchNo(batchNo);
                child.setParentTaskId(parent.getId());
                child.setFrameNo(extracted.getFrameNo());
                child.setFrameTimeMs(extracted.getFrameTimeMs());
                child.setConfidenceThreshold(th);
                child.setStatus("PENDING");
                child.setHitFlag(0);
                child = taskRepo.save(child);

                VideoFrame vf = new VideoFrame();
                vf.setBatchNo(batchNo);
                vf.setVideoFileId(video.getId());
                vf.setFrameFileId(frameFile.getId());
                vf.setParentTaskId(parent.getId());
                vf.setChildTaskId(child.getId());
                vf.setFrameNo(extracted.getFrameNo());
                vf.setFrameTimeMs(extracted.getFrameTimeMs());
                vf.setStatus("EXTRACTED");
                vf = videoFrameRepo.save(vf);

                try {
                    runDetectionTask(child, frameFile, model, th, user.getUserId());
                    vf.setStatus("DETECTED");
                    videoFrameRepo.save(vf);
                    successFrames++;
                    totalObjects += child.getTotalObjects() == null ? 0 : child.getTotalObjects();
                    if (child.getHitFlag() != null && child.getHitFlag() == 1) hitFrames++;
                } catch (Exception childEx) {
                    failedFrames++;
                    vf.setStatus("FAILED");
                    videoFrameRepo.save(vf);
                }
            }

            LocalDateTime finish = LocalDateTime.now();
            parent.setFinishTime(finish);
            parent.setCostMs((int) Duration.between(parentStart, finish).toMillis());
            parent.setTotalObjects(totalObjects);
            parent.setHitFlag(hitFrames > 0 ? 1 : 0);
            parent.setStatus(failedFrames > 0 ? (successFrames > 0 ? "PARTIAL_SUCCESS" : "FAILED") : "SUCCESS");
            if (failedFrames > 0) {
                parent.setErrorMessage("视频部分帧检测失败，成功 " + successFrames + " 帧，失败 " + failedFrames + " 帧");
            }
            taskRepo.save(parent);
        } catch (Exception e) {
            LocalDateTime finish = LocalDateTime.now();
            parent.setFinishTime(finish);
            parent.setCostMs((int) Duration.between(parentStart, finish).toMillis());
            parent.setStatus("FAILED");
            parent.setErrorMessage(e.getMessage());
            taskRepo.save(parent);
            throw e;
        }

        TaskDtos.VideoDetectResponse resp = new TaskDtos.VideoDetectResponse();
        resp.setTaskId(parent.getId());
        resp.setTaskNo(parent.getTaskNo());
        resp.setStatus(parent.getStatus());
        resp.setTaskType(parent.getTaskType());
        resp.setBatchNo(parent.getBatchNo());
        resp.setFrameCount(successFrames + failedFrames);
        resp.setSuccessFrames(successFrames);
        resp.setFailedFrames(failedFrames);
        resp.setHitFrames(hitFrames);
        resp.setTotalObjects(totalObjects);
        resp.setCostMs(parent.getCostMs());
        return resp;
    }

    @Transactional
    protected DetectionTask runDetectionTask(DetectionTask task,
                                             FileResource source,
                                             ModelVersion model,
                                             Double threshold,
                                             Long userId) throws Exception {
        LocalDateTime start = LocalDateTime.now();
        task.setStartTime(start);
        task.setStatus("RUNNING");
        taskRepo.save(task);

        try {
            InferenceClient.PredictResponse pred = inferenceClient.predict(
                    fileStorageService.getFile(source),
                    model.getModelPath(),
                    threshold);

            Map<String, DangerousItemCategory> byCode = categoryRepo.findAll().stream()
                    .collect(Collectors.toMap(c -> normalizeLabel(c.getCategoryCode()), c -> c, (a, b) -> a));

            int idx = 0;
            List<InferenceClient.DetectionBox> dets = pred.getDetections() == null
                    ? Collections.<InferenceClient.DetectionBox>emptyList()
                    : pred.getDetections();

            Long resultImageId = null;
            try {
                FileResource resultImg = saveResultImage(task.getTaskNo(), fileStorageService.getFile(source), dets, userId);
                resultImageId = resultImg.getId();
            } catch (Exception ignored) {
            }

            for (InferenceClient.DetectionBox d : dets) {
                DangerousItemCategory cat = resolveCategory(byCode, d.getLabel());
                if (cat == null) {
                    throw new IllegalStateException("危险品类别表缺少 UNKNOWN 默认类别");
                }

                DetectionResult r = new DetectionResult();
                r.setTaskId(task.getId());
                r.setCategoryId(cat.getId());
                r.setResultIndex(idx++);
                r.setLabelName(d.getLabel());
                r.setConfidenceScore(d.getScore());
                r.setBboxXmin(d.getXmin());
                r.setBboxYmin(d.getYmin());
                r.setBboxXmax(d.getXmax());
                r.setBboxYmax(d.getYmax());
                r.setResultImageId(resultImageId);
                resultRepo.save(r);
            }

            LocalDateTime finish = LocalDateTime.now();
            int cost = (int) Duration.between(start, finish).toMillis();
            task.setFinishTime(finish);
            task.setCostMs(cost);
            task.setTotalObjects(dets.size());
            task.setHitFlag(dets.isEmpty() ? 0 : 1);
            task.setStatus("SUCCESS");
            task.setErrorMessage(null);
            return taskRepo.save(task);
        } catch (Exception e) {
            LocalDateTime finish = LocalDateTime.now();
            int cost = (int) Duration.between(start, finish).toMillis();
            task.setFinishTime(finish);
            task.setCostMs(cost);
            task.setStatus("FAILED");
            task.setErrorMessage(e.getMessage());
            taskRepo.save(task);
            throw e;
        }
    }

    public Optional<DetectionTask> getTask(Long id) {
        return taskRepo.findById(id);
    }

    public List<DetectionTask> getChildTasks(Long parentTaskId) {
        return taskRepo.findByParentTaskIdOrderByFrameNoAsc(parentTaskId);
    }

    public List<VideoFrame> getVideoFrames(Long parentTaskId) {
        return videoFrameRepo.findByParentTaskIdOrderByFrameNoAsc(parentTaskId);
    }

    public List<DetectionResult> getResults(Long taskId) {
        return resultRepo.findByTaskIdOrderByResultIndexAsc(taskId);
    }

    public Optional<FileResource> getFileResource(Long id) {
        return id == null ? Optional.<FileResource>empty() : fileRepo.findById(id);
    }

    public Optional<FileResource> getResultImage(Long taskId) {
        Optional<DetectionResult> first = resultRepo.findFirstByTaskIdOrderByResultIndexAsc(taskId);
        if (!first.isPresent() || first.get().getResultImageId() == null) return Optional.empty();
        return fileRepo.findById(first.get().getResultImageId());
    }

    private FileResource saveResultImage(String taskNo, File srcFile, List<InferenceClient.DetectionBox> dets, Long userId) throws Exception {
        BufferedImage img = ImageIO.read(srcFile);
        if (img == null) throw new IllegalArgumentException("无法读取图片用于生成结果图");

        Graphics2D g = img.createGraphics();
        g.setStroke(new BasicStroke(3));
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(Color.RED);

        for (InferenceClient.DetectionBox d : dets) {
            if (d.getXmin() == null || d.getYmin() == null || d.getXmax() == null || d.getYmax() == null) continue;
            int x = d.getXmin();
            int y = d.getYmin();
            int w = Math.max(1, d.getXmax() - d.getXmin());
            int h = Math.max(1, d.getYmax() - d.getYmin());
            g.drawRect(x, y, w, h);
            String label = d.getLabel() + " " + String.format("%.2f", d.getScore());
            g.drawString(label, x, Math.max(20, y - 6));
        }
        g.dispose();

        Path outDir = fileStorageService.resolveUploadDir("results");
        String outName = "result_" + taskNo + ".png";
        Path outPath = outDir.resolve(outName);
        ImageIO.write(img, "png", outPath.toFile());
        return fileStorageService.registerExistingFile(outPath.toFile(), outName, "result_image", userId);
    }

    private ModelVersion resolveModel(Long modelVersionId) {
        if (modelVersionId != null) {
            return modelRepo.findById(modelVersionId).orElseThrow(() -> new IllegalArgumentException("模型不存在"));
        }
        return modelRepo.findByIsActive(1).orElseThrow(() -> new IllegalStateException("没有启用的模型版本"));
    }

    private Double resolveThreshold(Double threshold, ModelVersion model) {
        return threshold != null ? threshold : (model.getThresholdDefault() != null ? model.getThresholdDefault() : 0.25);
    }

    private TaskDtos.DetectResponse toDetectResponse(DetectionTask task) {
        TaskDtos.DetectResponse resp = new TaskDtos.DetectResponse();
        resp.setTaskId(task.getId());
        resp.setTaskNo(task.getTaskNo());
        resp.setStatus(task.getStatus());
        resp.setTaskType(task.getTaskType());
        resp.setTotalObjects(task.getTotalObjects());
        resp.setHitFlag(task.getHitFlag());
        resp.setCostMs(task.getCostMs());
        return resp;
    }

    private String genTaskNo(String prefix) {
        return prefix + System.currentTimeMillis() + String.format("%03d", new Random().nextInt(1000));
    }

    private String genBatchNo() {
        return "B" + System.currentTimeMillis() + String.format("%03d", new Random().nextInt(1000));
    }

    private DangerousItemCategory resolveCategory(Map<String, DangerousItemCategory> byCode, String label) {
        String normalized = normalizeLabel(label);
        DangerousItemCategory direct = byCode.get(normalized);
        if (direct != null) return direct;

        String alias = LABEL_ALIASES.get(normalized);
        if (alias != null) {
            DangerousItemCategory aliased = byCode.get(alias);
            if (aliased != null) return aliased;
        }
        return byCode.get("unknown");
    }

    private String normalizeLabel(String label) {
        if (label == null) return "";
        return label.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
    }

    private static Map<String, String> createLabelAliases() {
        Map<String, String> aliases = new HashMap<String, String>();
        aliases.put("folding_knife", "knife");
        aliases.put("straight_knife", "knife");
        aliases.put("utility_knife", "knife");
        aliases.put("multi_tool_knife", "knife");
        aliases.put("portable_charger_1", "powerbank");
        aliases.put("portable_charger_2", "powerbank");
        aliases.put("nonmetallic_lighter", "lighter");
        aliases.put("gun_component", "gun_part");
        aliases.put("gun_parts", "gun_part");
        aliases.put("battery", "powerbank");
        aliases.put("spray", "sprayer");
        return Collections.unmodifiableMap(aliases);
    }
}
