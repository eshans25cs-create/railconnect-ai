package com.railconnectai.audit;

import com.railconnectai.users.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(User actor, String action, String resourceType, String resourceId, String details) {
        auditLogRepository.save(new AuditLog(
                actor != null ? actor.getId() : null,
                actor != null ? actor.getEmail() : "SYSTEM",
                action,
                resourceType,
                resourceId,
                details
        ));
    }

    public List<AuditLog> recentLogs() {
        return auditLogRepository.findTop50ByOrderByCreatedAtDesc();
    }
}
