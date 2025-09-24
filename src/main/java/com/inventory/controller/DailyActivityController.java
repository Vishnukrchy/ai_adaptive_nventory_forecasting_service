package com.inventory.controller;

import com.inventory.model.dto.DailyActivityRequest;
import com.inventory.model.dto.DailyActivityResponse;
import com.inventory.model.response.ApiResponse;
import com.inventory.service.DailyActivityService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/activities")
public class DailyActivityController {
    private static final Logger logger = LoggerFactory.getLogger(DailyActivityController.class);
    private final DailyActivityService activityService;

    @Autowired
    public DailyActivityController(DailyActivityService activityService) {
        this.activityService = activityService;
    }

    @PostMapping
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DailyActivityResponse>> createActivity(
            @Valid @RequestBody DailyActivityRequest request,
            Authentication authentication) {
        
        String username = authentication.getName();
        String correlationId = MDC.get("correlationId");
        logger.info("Creating new activity - title: {}, correlationId: {}", request.getTitle(), correlationId);
        
        DailyActivityResponse response = activityService.createActivity(request, username);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Activity created successfully", response));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DailyActivityResponse>> getActivityById(@PathVariable Long id) {
        String correlationId = MDC.get("correlationId");
        logger.info("Fetching activity - id: {}, correlationId: {}", id, correlationId);
        
        DailyActivityResponse response = activityService.getActivityById(id);
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activity retrieved successfully", response));
    }

    @GetMapping
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<DailyActivityResponse>>> getAllActivities(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "activityDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        String correlationId = MDC.get("correlationId");
        logger.info("Fetching all activities - page: {}, size: {}, correlationId: {}", page, size, correlationId);
        
        Page<DailyActivityResponse> activities = activityService.getAllActivities(page, size, sortBy, sortDir);
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activities retrieved successfully", activities));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DailyActivityResponse>> updateActivity(
            @PathVariable Long id,
            @Valid @RequestBody DailyActivityRequest request) {
        
        String correlationId = MDC.get("correlationId");
        logger.info("Updating activity - id: {}, correlationId: {}", id, correlationId);
        
        DailyActivityResponse response = activityService.updateActivity(id, request);
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activity updated successfully", response));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteActivity(@PathVariable Long id) {
        String correlationId = MDC.get("correlationId");
        logger.info("Deleting activity - id: {}, correlationId: {}", id, correlationId);
        
        activityService.deleteActivity(id);
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activity deleted successfully", null));
    }

    @GetMapping("/date-range")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<DailyActivityResponse>>> getActivitiesByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        String correlationId = MDC.get("correlationId");
        logger.info("Fetching activities by date range - start: {}, end: {}, correlationId: {}", 
                  startDate, endDate, correlationId);
        
        Page<DailyActivityResponse> activities = activityService.getActivitiesByDateRange(
                startDate, endDate, page, size);
                
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activities retrieved successfully", activities));
    }

    @GetMapping("/type/{activityType}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<DailyActivityResponse>>> getActivitiesByType(
            @PathVariable String activityType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        String correlationId = MDC.get("correlationId");
        logger.info("Fetching activities by type - type: {}, correlationId: {}", activityType, correlationId);
        
        Page<DailyActivityResponse> activities = activityService.getActivitiesByType(activityType, page, size);
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activities retrieved successfully", activities));
    }

    @GetMapping("/assigned/{username}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<DailyActivityResponse>>> getActivitiesByAssignedTo(
            @PathVariable String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        String correlationId = MDC.get("correlationId");
        logger.info("Fetching activities assigned to - user: {}, correlationId: {}", username, correlationId);
        
        Page<DailyActivityResponse> activities = activityService.getActivitiesByAssignedTo(username, page, size);
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activities retrieved successfully", activities));
    }

    @PatchMapping("/{id}/status/{status}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DailyActivityResponse>> updateActivityStatus(
            @PathVariable Long id,
            @PathVariable String status) {
        
        String correlationId = MDC.get("correlationId");
        logger.info("Updating activity status - id: {}, status: {}, correlationId: {}", id, status, correlationId);
        
        DailyActivityResponse response = activityService.updateActivityStatus(id, status);
        return ResponseEntity
                .ok(new ApiResponse<>(true, "Activity status updated successfully", response));
    }
}
