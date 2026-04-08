package com.security.detection.service;

import com.security.detection.entity.FileResource;
import com.security.detection.repo.FileResourceRepository;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;

@Service
public class FileStorageService {

    @Value("${app.upload-dir}")
    private String uploadDir;

    private final FileResourceRepository repo;

    public FileStorageService(FileResourceRepository repo) {
        this.repo = repo;
    }

    public FileResource saveUpload(MultipartFile file, String fileType, Long uploadedBy) throws Exception {
        return saveUpload(file, fileType, null, uploadedBy);
    }

    public FileResource saveUpload(MultipartFile file, String fileType, String subDir, Long uploadedBy) throws Exception {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("文件为空");
        String original = file.getOriginalFilename();
        String suffix = extOf(original);
        byte[] bytes = file.getBytes();
        String md5 = DigestUtils.md5DigestAsHex(bytes);

        Path dir = resolveUploadDir(subDir);
        Files.createDirectories(dir);

        String storedName = System.currentTimeMillis() + "_" + md5.substring(0, 8) + (suffix.isEmpty() ? "" : "." + suffix);
        Path storedPath = dir.resolve(storedName);

        try (FileOutputStream fos = new FileOutputStream(storedPath.toFile())) {
            fos.write(bytes);
        }

        return registerExistingFile(storedPath.toFile(), original == null ? storedName : original, fileType, uploadedBy);
    }

    public Path resolveUploadDir(String subDir) throws Exception {
        Path dir = Paths.get(uploadDir);
        if (StringUtils.isNotBlank(subDir)) {
            dir = dir.resolve(subDir);
        }
        Files.createDirectories(dir);
        return dir.toAbsolutePath();
    }

    public FileResource registerExistingFile(File file, String displayName, String fileType, Long uploadedBy) throws Exception {
        if (file == null || !file.exists()) throw new IllegalArgumentException("文件不存在，无法登记");
        String suffix = extOf(displayName != null ? displayName : file.getName());
        String md5 = null;
        try {
            if (file.length() <= 20L * 1024L * 1024L) {
                md5 = DigestUtils.md5DigestAsHex(Files.readAllBytes(file.toPath()));
            }
        } catch (Exception ignored) {
        }

        FileResource fr = new FileResource();
        fr.setFileName(StringUtils.isNotBlank(displayName) ? displayName : file.getName());
        fr.setFileType(fileType);
        fr.setFileSuffix(suffix);
        fr.setFilePath(file.getAbsolutePath());
        fr.setFileUrl(buildFileUrl(file));
        fr.setFileSize(file.length());
        fr.setMd5(md5);
        fr.setUploadedBy(uploadedBy);
        fr.setUploadedAt(LocalDateTime.now());
        return repo.save(fr);
    }

    public String buildFileUrl(File file) {
        Path base = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path current = file.toPath().toAbsolutePath().normalize();
        if (current.startsWith(base)) {
            String rel = base.relativize(current).toString().replace(File.separatorChar, '/');
            return "/uploads/" + rel;
        }
        return "/uploads/" + file.getName();
    }

    public File getFile(FileResource fr) {
        return new File(fr.getFilePath());
    }

    private String extOf(String fileName) {
        if (StringUtils.isBlank(fileName) || !fileName.contains(".")) return "";
        return fileName.substring(fileName.lastIndexOf('.') + 1);
    }
}
