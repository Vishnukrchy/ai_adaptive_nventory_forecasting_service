package com.inventory.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DailyActivityRequest {
    private Long id;
    
    @NotBlank(message = "Activity title is required")
    private String title;
    
    private String description;
    
    @NotNull(message = "Activity date is required")
    private LocalDateTime activityDate;
    
    private String activityType;
    private String status;
    private Integer priority;
    private String assignedTo;
    private String createdBy;
}
