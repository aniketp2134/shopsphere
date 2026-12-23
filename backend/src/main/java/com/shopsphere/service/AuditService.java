package com.shopsphere.service;

import com.shopsphere.entity.AuditLog;
import com.shopsphere.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(String actorEmail, String action, String entityType, String entityId, String details) {
        auditLogRepository.save(new AuditLog(actorEmail, action, entityType, entityId, details));
    }

    public List<AuditLog> getRecentLogs() {
        return auditLogRepository.findTop50ByOrderByCreatedAtDesc();
    }
}
