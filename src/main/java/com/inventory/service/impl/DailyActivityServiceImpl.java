package com.inventory.service.impl;

import com.inventory.exception.ResourceNotFoundException;
import com.inventory.model.dto.DailyActivityRequest;
import com.inventory.model.dto.DailyActivityResponse;
import com.inventory.model.entity.DailyActivity;
import com.inventory.repository.DailyActivityRepository;
import com.inventory.service.DailyActivityService;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class DailyActivityServiceImpl implements DailyActivityService {
    private static final Logger logger = LoggerFactory.getLogger(DailyActivityServiceImpl.class);
    private final DailyActivityRepository activityRepository;
    private final ModelMapper modelMapper;

    public DailyActivityServiceImpl(DailyActivityRepository activityRepository, ModelMapper modelMapper) {
        this.activityRepository = activityRepository;
        this.modelMapper = modelMapper;
    }

    @Override
    @Transactional
    public DailyActivityResponse createActivity(DailyActivityRequest request, String username) {
        logger.info("Creating new activity: {}", request.getTitle());
        
        DailyActivity activity = modelMapper.map(request, DailyActivity.class);
        activity.setCreatedBy(username);
        activity.setCreatedAt(LocalDateTime.now());
        activity.setUpdatedAt(LocalDateTime.now());
        
        DailyActivity savedActivity = activityRepository.save(activity);
        return modelMapper.map(savedActivity, DailyActivityResponse.class);
    }

    @Override
    @Transactional(readOnly = true)
    public DailyActivityResponse getActivityById(Long id) {
        logger.info("Fetching activity with id: {}", id);
        
        DailyActivity activity = activityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + id));
                
        return modelMapper.map(activity, DailyActivityResponse.class);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DailyActivityResponse> getAllActivities(int page, int size, String sortBy, String sortDir) {
        logger.info("Fetching all activities - page: {}, size: {}", page, size);
        
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        
        Pageable pageable = PageRequest.of(page, size, sort);
        return activityRepository.findAll(pageable)
                .map(activity -> modelMapper.map(activity, DailyActivityResponse.class));
    }

    @Override
    @Transactional
    public DailyActivityResponse updateActivity(Long id, DailyActivityRequest request) {
        logger.info("Updating activity with id: {}", id);
        
        return activityRepository.findById(id).map(activity -> {
            modelMapper.map(request, activity);
            activity.setUpdatedAt(LocalDateTime.now());
            DailyActivity updatedActivity = activityRepository.save(activity);
            return modelMapper.map(updatedActivity, DailyActivityResponse.class);
        }).orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + id));
    }

    @Override
    @Transactional
    public void deleteActivity(Long id) {
        logger.info("Deleting activity with id: {}", id);
        
        DailyActivity activity = activityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + id));
                
        activityRepository.delete(activity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DailyActivityResponse> getActivitiesByDateRange(LocalDate startDate, LocalDate endDate, int page, int size) {
        logger.info("Fetching activities between {} and {}", startDate, endDate);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("activityDate").descending());
        return activityRepository.findByActivityDateBetween(
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay(),
                pageable
        ).map(activity -> modelMapper.map(activity, DailyActivityResponse.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DailyActivityResponse> getActivitiesByType(String activityType, int page, int size) {
        logger.info("Fetching activities of type: {}", activityType);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("activityDate").descending());
        return activityRepository.findByActivityType(activityType, pageable)
                .map(activity -> modelMapper.map(activity, DailyActivityResponse.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DailyActivityResponse> getActivitiesByAssignedTo(String assignedTo, int page, int size) {
        logger.info("Fetching activities assigned to: {}", assignedTo);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("activityDate").descending());
        return activityRepository.findByAssignedTo(assignedTo, pageable)
                .map(activity -> modelMapper.map(activity, DailyActivityResponse.class));
    }

    @Override
    @Transactional
    public DailyActivityResponse updateActivityStatus(Long id, String status) {
        logger.info("Updating status of activity {} to {}", id, status);
        
        return activityRepository.findById(id).map(activity -> {
            activity.setStatus(status);
            activity.setUpdatedAt(LocalDateTime.now());
            DailyActivity updatedActivity = activityRepository.save(activity);
            return modelMapper.map(updatedActivity, DailyActivityResponse.class);
        }).orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + id));
    }
}
