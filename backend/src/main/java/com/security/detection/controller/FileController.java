package com.security.detection.controller;

import com.security.detection.common.ApiResponse;
import com.security.detection.entity.FileResource;
import com.security.detection.security.CurrentUser;
import com.security.detection.security.UserPrincipal;
import com.security.detection.service.AuditService;
import com.security.detection.service.FileStorageService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    public FileController(FileStorageService fileStorageService, AuditService auditService) {
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
    }

    @PostMapping("/upload")
    public ApiResponse<FileResource> upload(@RequestParam("file") MultipartFile file, HttpServletRequest request) throws Exception {
        UserPrincipal cu = CurrentUser.get();
        FileResource fr = fileStorageService.saveUpload(file, "image", cu.getUserId());
        auditService.log(cu.getUserId(), cu.getUsername(), "UPLOAD", "FILE", fr.getId(),
                request.getRequestURI(), AuditService.getClientIp(request), "SUCCESS", "上传文件 " + fr.getFileName());
        return ApiResponse.ok(fr);
    }
}
