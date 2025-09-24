package com.inventory.repository;

import com.inventory.model.entity.DailyActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface DailyActivityRepository extends JpaRepository<DailyActivity, Long> {
    
    Page<DailyActivity> findByActivityDateBetween(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    Page<DailyActivity> findByActivityType(String activityType, Pageable pageable);
    
    Page<DailyActivity> findByAssignedTo(String assignedTo, Pageable pageable);
    
    @Query("SELECT a FROM DailyActivity a WHERE LOWER(a.title) LIKE LOWER(concat('%', :query, '%')) OR " +
           "LOWER(a.description) LIKE LOWER(concat('%', :query, '%'))")
    Page<DailyActivity> searchActivities(@Param("query") String query, Pageable pageable);
    
    @Query("SELECT a FROM DailyActivity a WHERE a.assignedTo = :assignedTo AND a.status = :status")
    Page<DailyActivity> findByAssignedToAndStatus(@Param("assignedTo") String assignedTo, 
                                                @Param("status") String status, 
                                                Pageable pageable);
}
