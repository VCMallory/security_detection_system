package com.security.detection.service;

import com.security.detection.entity.AuditLog;
import com.security.detection.repo.AuditLogRepository;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;

@Service
public class AuditService {

    private final AuditLogRepository repo;

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    public void log(Long operatorId, String operatorName, String operationType, String bizType,
                    Long bizId, String requestUri, String ip, String result, String detail) {
        AuditLog log = new AuditLog();
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setOperationType(operationType);
        log.setBizType(bizType);
        log.setBizId(bizId);
        log.setRequestUri(requestUri);
        log.setIpAddress(ip);
        log.setOperationResult(result);
        log.setDetail(detail);
        repo.save(log);
    }

    public static String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) return xff.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
