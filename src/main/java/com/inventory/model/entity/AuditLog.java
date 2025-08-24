package com.inventory.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs",
        indexes = {
                @Index(name = "idx_audit_timestamp", columnList = "timestamp"),
                @Index(name = "idx_audit_user_id", columnList = "user_id"),
                @Index(name = "idx_audit_event_type", columnList = "event_type"),
                @Index(name = "idx_audit_endpoint", columnList = "endpoint"),
                @Index(name = "idx_audit_correlation_id", columnList = "correlation_id"),
                @Index(name = "idx_audit_user_event", columnList = "user_id, event_type"),
                @Index(name = "idx_audit_timestamp_event", columnList = "timestamp, event_type")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Timestamp is required")
    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    @Column(name = "user_id")
    private Long userId;

    @Column(length = 50)
    private String username;

    @NotBlank(message = "Event type is required")
    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(length = 200)
    private String endpoint;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(name = "request_ip", length = 45)
    private String requestIp;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "session_id", length = 100)
    private String sessionId;

    @NotBlank(message = "Correlation ID is required")
    @Column(name = "correlation_id", nullable = false, length = 36)
    private String correlationId;

    @Column(name = "execution_time_ms")
    private Long executionTimeMs;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(name = "request_payload", columnDefinition = "TEXT")
    private String requestPayload;

    @Column(name = "response_payload", columnDefinition = "TEXT")
    private String responsePayload;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "stack_trace", columnDefinition = "TEXT")
    private String stackTrace;

    @Enumerated(EnumType.STRING)
    @Column(name = "log_level", length = 10)
    @Builder.Default
    private LogLevel logLevel = LogLevel.INFO;

    @Column(name = "entity_type", length = 50)
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "old_value", columnDefinition = "TEXT")
    private String oldValue;

    @Column(name = "new_value", columnDefinition = "TEXT")
    private String newValue;

    public enum LogLevel {
        DEBUG, INFO, WARN, ERROR
    }

    // Event types constants
    public static class EventTypes {
        public static final String USER_REGISTRATION = "USER_REGISTRATION";
        public static final String USER_LOGIN = "USER_LOGIN";
        public static final String USER_LOGOUT = "USER_LOGOUT";
        public static final String USER_LOGIN_FAILED = "USER_LOGIN_FAILED";

        public static final String PRODUCT_CREATED = "PRODUCT_CREATED";
        public static final String PRODUCT_UPDATED = "PRODUCT_UPDATED";
        public static final String PRODUCT_DELETED = "PRODUCT_DELETED";

        public static final String SALES_RECORDED = "SALES_RECORDED";
        public static final String SALES_UPDATED = "SALES_UPDATED";

        public static final String FORECAST_GENERATED = "FORECAST_GENERATED";
        public static final String FORECAST_UPDATED = "FORECAST_UPDATED";

        public static final String PURCHASE_ORDER_CREATED = "PURCHASE_ORDER_CREATED";
        public static final String PURCHASE_ORDER_RECEIVED = "PURCHASE_ORDER_RECEIVED";
        public static final String PURCHASE_ORDER_CANCELLED = "PURCHASE_ORDER_CANCELLED";

        public static final String INVENTORY_UPDATED = "INVENTORY_UPDATED";
        public static final String STOCK_ALERT = "STOCK_ALERT";

        public static final String API_REQUEST = "API_REQUEST";
        public static final String API_ERROR = "API_ERROR";

        public static final String LLM_PARSE_REQUEST = "LLM_PARSE_REQUEST";
        public static final String LLM_PARSE_SUCCESS = "LLM_PARSE_SUCCESS";
        public static final String LLM_PARSE_FAILED = "LLM_PARSE_FAILED";

        public static final String SYSTEM_ERROR = "SYSTEM_ERROR";
        public static final String SECURITY_VIOLATION = "SECURITY_VIOLATION";
    }

    // Builder helper methods
    public static AuditLogBuilder apiRequest(String endpoint, String method, Long userId, String correlationId) {
        return AuditLog.builder()
                .eventType(EventTypes.API_REQUEST)
                .endpoint(endpoint)
                .httpMethod(method)
                .userId(userId)
                .correlationId(correlationId)
                .logLevel(LogLevel.INFO);
    }

    public static AuditLogBuilder businessEvent(String eventType, Long userId, String correlationId) {
        return AuditLog.builder()
                .eventType(eventType)
                .userId(userId)
                .correlationId(correlationId)
                .logLevel(LogLevel.INFO);
    }

    public static AuditLogBuilder error(String eventType, String errorMessage, String correlationId) {
        return AuditLog.builder()
                .eventType(eventType)
                .errorMessage(errorMessage)
                .correlationId(correlationId)
                .logLevel(LogLevel.ERROR);
    }
}