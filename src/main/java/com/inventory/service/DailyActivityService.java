package com.inventory.service;

import com.inventory.model.dto.DailyActivityRequest;
import com.inventory.model.dto.DailyActivityResponse;
import org.springframework.data.domain.Page;

import java.time.LocalDate;

public interface DailyActivityService {
    DailyActivityResponse createActivity(DailyActivityRequest request, String username);
    DailyActivityResponse updateActivity(Long id, DailyActivityRequest request);
    DailyActivityResponse getActivityById(Long id);
    Page<DailyActivityResponse> getAllActivities(int page, int size, String sortBy, String sortDir);
    Page<DailyActivityResponse> getActivitiesByDateRange(LocalDate startDate, LocalDate endDate, int page, int size);
    Page<DailyActivityResponse> getActivitiesByType(String activityType, int page, int size);
    Page<DailyActivityResponse> getActivitiesByAssignedTo(String assignedTo, int page, int size);
    void deleteActivity(Long id);
    DailyActivityResponse updateActivityStatus(Long id, String status);
}
