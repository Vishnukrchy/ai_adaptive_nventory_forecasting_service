package com.inventory.service;


import com.inventory.model.entity.AuditLog;
import com.inventory.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class AuditLogService {

    private static final Logger logger = LoggerFactory.getLogger(AuditLogService.class);

    @Autowired
    private AuditLogRepository auditLogRepository;

    /**
     * Log an event asynchronously for better performance
     */
    @Async
    public void logEvent(Long userId, String eventType, String endpoint, String details, String correlationId) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setUserId(userId);
            auditLog.setEventType(eventType);
            auditLog.setEndpoint(endpoint);
            auditLog.setDetails(details);
            auditLog.setCorrelationId(correlationId);
            auditLog.setTimestamp(LocalDateTime.now());

            auditLogRepository.save(auditLog);

            logger.debug("Audit log saved: {} - {}", eventType, correlationId);

        } catch (Exception e) {
            logger.error("Failed to save audit log: {}", e.getMessage(), e);
            // Don't throw exception to avoid impacting main business flow
        }
    }

    /**
     * Log API request/response
     */
    @Async
    public void logApiRequest(Long userId, String method, String endpoint,
                              int statusCode, String correlationId) {
        try {
            String eventType = "API_REQUEST";
            String details = String.format("Method: %s, Status: %d", method, statusCode);

            logEvent(userId, eventType, endpoint, details, correlationId);

        } catch (Exception e) {
            logger.error("Failed to log API request: {}", e.getMessage(), e);
        }
    }

    /**
     * Get audit logs by user ID
     */
    @Transactional(readOnly = true)
    public List<AuditLog> getLogsByUserId(Long userId) {
        try {
            return (List<AuditLog>) auditLogRepository.findByUserIdOrderByTimestampDesc(userId, null);
        } catch (Exception e) {
            logger.error("Error retrieving audit logs for user {}: {}", userId, e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Get audit logs by correlation ID
     */
    @Transactional(readOnly = true)
    public List<AuditLog> getLogsByCorrelationId(String correlationId) {
        try {
            return auditLogRepository.findByCorrelationIdOrderByTimestampDesc(correlationId);
        } catch (Exception e) {
            logger.error("Error retrieving audit logs for correlation ID {}: {}", correlationId, e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Get recent audit logs
     */
    @Transactional(readOnly = true)
    public List<AuditLog> getRecentLogs(int limit) {
        try {
            return auditLogRepository.findTopNByOrderByTimestampDesc(limit);
        } catch (Exception e) {
            logger.error("Error retrieving recent audit logs: {}", e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Clean old audit logs (runs periodically)
     */
    @Transactional
    public void cleanOldLogs(int daysToKeep) {
        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysToKeep);
            int deletedCount = auditLogRepository.deleteByTimestampBefore(cutoffDate);

            logger.info("Cleaned {} old audit logs (older than {} days)", deletedCount, daysToKeep);

        } catch (Exception e) {
            logger.error("Error cleaning old audit logs: {}", e.getMessage(), e);
        }
    }


}
