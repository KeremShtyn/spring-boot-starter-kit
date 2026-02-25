package com.springstarterkit.common.audit;

import com.springstarterkit.common.dto.PagedResponse;
import com.springstarterkit.common.dto.PaginationRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void log(AuditAction action, String entityType, String entityId,
                    String userId, String username, String details,
                    String ipAddress, String userAgent) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .userId(userId)
                    .username(username)
                    .details(details)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .build();
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to save audit log", e);
        }
    }

    public PagedResponse<AuditLog> getAuditLogs(PaginationRequest paginationRequest) {
        return PagedResponse.from(
                auditLogRepository.findAll(paginationRequest.toPageable()));
    }

    public PagedResponse<AuditLog> getAuditLogsByUserId(String userId, PaginationRequest paginationRequest) {
        return PagedResponse.from(
                auditLogRepository.findByUserId(userId, paginationRequest.toPageable()));
    }
}
