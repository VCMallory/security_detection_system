package com.security.detection.service;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class VideoFrameExtractionService {

    @Value("${app.ffmpeg-bin:ffmpeg}")
    private String ffmpegBin;

    private final FileStorageService fileStorageService;

    public VideoFrameExtractionService(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @Data
    public static class ExtractedFrame {
        private File file;
        private Integer frameNo;
        private Integer frameTimeMs;
    }

    public List<ExtractedFrame> extractFrames(File videoFile, String batchNo, Integer frameIntervalSeconds, Integer maxFrames) throws Exception {
        int interval = frameIntervalSeconds == null || frameIntervalSeconds < 1 ? 1 : frameIntervalSeconds;
        int limit = maxFrames == null || maxFrames < 1 ? 12 : maxFrames;

        Path outDir = fileStorageService.resolveUploadDir("video_frames/" + batchNo);
        Files.createDirectories(outDir);

        List<String> cmd = new ArrayList<String>();
        cmd.add(ffmpegBin);
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(videoFile.getAbsolutePath());
        cmd.add("-vf");
        cmd.add("fps=1/" + interval);
        cmd.add("-frames:v");
        cmd.add(String.valueOf(limit));
        cmd.add(outDir.resolve("frame_%05d.jpg").toString());

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process p = pb.start();

        StringBuilder log = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) {
                log.append(line).append('\n');
            }
        }
        int code = p.waitFor();
        if (code != 0) {
            throw new IllegalStateException("视频抽帧失败，请确认 ffmpeg 已安装。详情：" + log.toString());
        }

        List<Path> images = Files.list(outDir)
                .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".jpg"))
                .sorted(Comparator.comparing(Path::toString))
                .collect(Collectors.toList());

        if (images.isEmpty()) {
            throw new IllegalStateException("抽帧完成，但未生成任何图片帧");
        }

        List<ExtractedFrame> list = new ArrayList<ExtractedFrame>();
        for (int i = 0; i < images.size(); i++) {
            ExtractedFrame ef = new ExtractedFrame();
            ef.setFile(images.get(i).toFile());
            ef.setFrameNo(i + 1);
            ef.setFrameTimeMs(i * interval * 1000);
            list.add(ef);
        }
        return list;
    }
}
