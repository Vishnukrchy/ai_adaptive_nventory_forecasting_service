package com.inventory.repository;


import com.inventory.model.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByUserId(Long userId);

    List<AuditLog> findByEventType(String eventType);

    List<AuditLog> findByCorrelationId(String correlationId);

    List<AuditLog> findByTimestampBetween(LocalDateTime startTime, LocalDateTime endTime);

    Page<AuditLog> findByUserIdOrderByTimestampDesc(Long userId, Pageable pageable);

    Page<AuditLog> findByEventTypeOrderByTimestampDesc(String eventType, Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE al.logLevel = :logLevel ORDER BY al.timestamp DESC")
    Page<AuditLog> findByLogLevel(@Param("logLevel") AuditLog.LogLevel logLevel, Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE al.endpoint LIKE %:endpoint% ORDER BY al.timestamp DESC")
    List<AuditLog> findByEndpointContaining(@Param("endpoint") String endpoint);

    @Query("SELECT al FROM AuditLog al WHERE al.statusCode = :statusCode ORDER BY al.timestamp DESC")
    List<AuditLog> findByStatusCode(@Param("statusCode") Integer statusCode);

    @Query("SELECT al FROM AuditLog al WHERE al.statusCode >= 400 ORDER BY al.timestamp DESC")
    Page<AuditLog> findErrorLogs(Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE al.userId = :userId AND al.eventType IN :eventTypes " +
            "ORDER BY al.timestamp DESC")
    List<AuditLog> findUserActivityLogs(@Param("userId") Long userId, @Param("eventTypes") List<String> eventTypes);

    @Query("SELECT al.eventType, COUNT(al) FROM AuditLog al WHERE al.timestamp BETWEEN :startTime AND :endTime " +
            "GROUP BY al.eventType ORDER BY COUNT(al) DESC")
    List<Object[]> getEventTypeStatistics(@Param("startTime") LocalDateTime startTime,
                                          @Param("endTime") LocalDateTime endTime);

    @Query("SELECT al.requestIp, COUNT(al) FROM AuditLog al WHERE al.timestamp BETWEEN :startTime AND :endTime " +
            "GROUP BY al.requestIp ORDER BY COUNT(al) DESC")
    List<Object[]> getRequestStatisticsByIp(@Param("startTime") LocalDateTime startTime,
                                            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT COUNT(al) FROM AuditLog al WHERE al.eventType = :eventType AND al.timestamp BETWEEN :startTime AND :endTime")
    long countByEventTypeInPeriod(@Param("eventType") String eventType,
                                  @Param("startTime") LocalDateTime startTime,
                                  @Param("endTime") LocalDateTime endTime);

    @Query("SELECT al FROM AuditLog al WHERE al.entityType = :entityType AND al.entityId = :entityId " +
            "ORDER BY al.timestamp DESC")
    List<AuditLog> findEntityAuditTrail(@Param("entityType") String entityType, @Param("entityId") Long entityId);

    @Query("SELECT AVG(al.executionTimeMs) FROM AuditLog al WHERE al.endpoint = :endpoint " +
            "AND al.executionTimeMs IS NOT NULL AND al.timestamp BETWEEN :startTime AND :endTime")
    Double getAverageExecutionTime(@Param("endpoint") String endpoint,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime);

    @Query("SELECT al FROM AuditLog al WHERE al.executionTimeMs > :threshold ORDER BY al.executionTimeMs DESC")
    List<AuditLog> findSlowRequests(@Param("threshold") Long threshold);

    @Query("SELECT DATE(al.timestamp), COUNT(al) FROM AuditLog al WHERE al.eventType = 'API_REQUEST' " +
            "AND al.timestamp BETWEEN :startTime AND :endTime GROUP BY DATE(al.timestamp)")
    List<Object[]> getDailyRequestCounts(@Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime);

    @Query("SELECT al FROM AuditLog al WHERE al.errorMessage IS NOT NULL ORDER BY al.timestamp DESC")
    Page<AuditLog> findLogsWithErrors(Pageable pageable);

    // Cleanup methods
    @Query("DELETE FROM AuditLog al WHERE al.timestamp < :cutoffDate")
    void deleteOldLogs(@Param("cutoffDate") LocalDateTime cutoffDate);

    @Query("SELECT COUNT(al) FROM AuditLog al WHERE al.timestamp < :cutoffDate")
    long countOldLogs(@Param("cutoffDate") LocalDateTime cutoffDate);
    @Query("SELECT al FROM AuditLog al ORDER BY al.timestamp DESC")
    List<AuditLog> findByCorrelationIdOrderByTimestampDesc(String correlationId);
    @Query("SELECT al FROM AuditLog al ORDER BY al.timestamp DESC")
    List<AuditLog> findTopNByOrderByTimestampDesc(int limit);
    @Query("SELECT al FROM AuditLog al WHERE al.timestamp < :cutoffDate ORDER BY al.timestamp DESC")
    int deleteByTimestampBefore(LocalDateTime cutoffDate);
}