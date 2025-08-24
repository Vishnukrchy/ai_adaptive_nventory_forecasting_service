package com.inventory.controller;

import com.inventory.model.response.ApiResponse;
import com.inventory.repository.ProductRepository;
import com.inventory.repository.SalesRepository;
import com.inventory.repository.UserRepository;
import com.inventory.repository.ForecastRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private static final Logger logger = LoggerFactory.getLogger(HealthController.class);

    @Autowired
    private DataSource dataSource;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SalesRepository salesRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ForecastRepository forecastRepository;

    /**
     * Basic health check - publicly accessible
     */
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getHealthStatus() {
        logger.info("Health check requested");

        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("timestamp", LocalDateTime.now());
        health.put("application", "Adaptive Inventory Forecasting Service");
        health.put("version", "1.0.0");

        // Test database connectivity
        try (Connection connection = dataSource.getConnection()) {
            health.put("database", "UP");
            health.put("databaseUrl", connection.getMetaData().getURL());
        } catch (Exception e) {
            logger.error("Database health check failed", e);
            health.put("database", "DOWN");
            health.put("databaseError", e.getMessage());
        }

        ApiResponse<Map<String, Object>> response = new ApiResponse<>(
                true,
                "Health check completed",
                health
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Detailed health metrics - requires authentication
     */
    @GetMapping("/metrics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDetailedMetrics() {
        logger.info("Detailed health metrics requested");

        Map<String, Object> metrics = new HashMap<>();

        try {
            // Database counts
            long totalProducts = productRepository.count();
            long totalSales = salesRepository.count();
            long totalUsers = userRepository.count();
            long totalForecasts = forecastRepository.count();

            metrics.put("totalProducts", totalProducts);
            metrics.put("totalSales", totalSales);
            metrics.put("totalUsers", totalUsers);
            metrics.put("totalForecasts", totalForecasts);

            // Product statistics
            long lowStockCount = productRepository.findLowStockProducts().size();
            long reorderNeededCount = productRepository.findProductsNeedingRestock().size();

            metrics.put("lowStockProducts", lowStockCount);
            metrics.put("reorderNeededProducts", reorderNeededCount);

            // Recent activity (last 24 hours)
            LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
            long recentSales = salesRepository.findBySaleDateBetween(yesterday, LocalDateTime.now()).size();
            long recentForecasts = forecastRepository.findByForecastDateBetween(yesterday, LocalDateTime.now()) .size();

            metrics.put("salesLast24Hours", recentSales);
            metrics.put("forecastsLast24Hours", recentForecasts);

            // System information
            Runtime runtime = Runtime.getRuntime();
            metrics.put("memoryUsed", runtime.totalMemory() - runtime.freeMemory());
            metrics.put("memoryTotal", runtime.totalMemory());
            metrics.put("memoryMax", runtime.maxMemory());
            metrics.put("availableProcessors", runtime.availableProcessors());

            metrics.put("timestamp", LocalDateTime.now());
            metrics.put("status", "HEALTHY");

        } catch (Exception e) {
            logger.error("Error gathering health metrics", e);
            metrics.put("status", "DEGRADED");
            metrics.put("error", e.getMessage());
        }

        ApiResponse<Map<String, Object>> response = new ApiResponse<>(
                true,
                "Health metrics retrieved successfully",
                metrics
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Database connectivity test
     */
    @GetMapping("/database")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testDatabaseConnection() {
        logger.info("Database connectivity test requested");

        Map<String, Object> dbStatus = new HashMap<>();

        try (Connection connection = dataSource.getConnection()) {
            dbStatus.put("status", "UP");
            dbStatus.put("url", connection.getMetaData().getURL());
            dbStatus.put("driverName", connection.getMetaData().getDriverName());
            dbStatus.put("driverVersion", connection.getMetaData().getDriverVersion());
            dbStatus.put("productName", connection.getMetaData().getDatabaseProductName());
            dbStatus.put("productVersion", connection.getMetaData().getDatabaseProductVersion());
            dbStatus.put("connectionValid", connection.isValid(5));
            dbStatus.put("timestamp", LocalDateTime.now());

            // Test simple query
            var statement = connection.createStatement();
            var resultSet = statement.executeQuery("SELECT 1 as test");
            resultSet.next();
            dbStatus.put("queryTest", resultSet.getInt("test") == 1 ? "PASS" : "FAIL");

        } catch (Exception e) {
            logger.error("Database connectivity test failed", e);
            dbStatus.put("status", "DOWN");
            dbStatus.put("error", e.getMessage());
            dbStatus.put("timestamp", LocalDateTime.now());
        }

        ApiResponse<Map<String, Object>> response = new ApiResponse<>(
                true,
                "Database connectivity test completed",
                dbStatus
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Application readiness check
     */
    @GetMapping("/ready")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getReadinessStatus() {
        logger.info("Readiness check requested");

        Map<String, Object> readiness = new HashMap<>();
        boolean isReady = true;

        // Check database
        try (Connection connection = dataSource.getConnection()) {
            readiness.put("database", connection.isValid(2));
        } catch (Exception e) {
            logger.error("Database readiness check failed", e);
            readiness.put("database", false);
            isReady = false;
        }

        // Check essential repositories
        try {
            productRepository.count();
            readiness.put("productRepository", true);
        } catch (Exception e) {
            logger.error("Product repository check failed", e);
            readiness.put("productRepository", false);
            isReady = false;
        }

        readiness.put("ready", isReady);
        readiness.put("timestamp", LocalDateTime.now());

        ApiResponse<Map<String, Object>> response = new ApiResponse<>(
                true,
                isReady ? "Application is ready" : "Application is not ready",
                readiness
        );

        return isReady ? ResponseEntity.ok(response) :
                ResponseEntity.status(503).body(response);
    }
}