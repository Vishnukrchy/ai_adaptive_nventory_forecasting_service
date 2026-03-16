package com.inventory.controller;



import com.inventory.model.entity.Forecast;
import com.inventory.model.response.ApiResponse;
import com.inventory.service.ForecastService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/forecasts")
@CrossOrigin(origins = "*", maxAge = 3600)
public class 2ForecastController {

    private static final Logger logger = LoggerFactory.getLogger(ForecastController.class);

    @Autowired
    private ForecastService forecastService;

    /**
     * Get forecasts within date range
     */
    @GetMapping
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<Forecast>>> getForecastsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching forecasts between {} and {}, correlationId: {}", start, end, correlationId);

        try {
            if (start.isAfter(end)) {
                ApiResponse<List<Forecast>> response = new ApiResponse<>(
                        false,
                        "Start date must be before end date",
                        null
                );
                return ResponseEntity.badRequest().body(response);
            }

            List<Forecast> forecasts = forecastService.getForecastsByDateRange(start, end);

            ApiResponse<List<Forecast>> response = new ApiResponse<>(
                    true,
                    String.format("Found %d forecasts in date range", forecasts.size()),
                    forecasts
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching forecasts by date range: {}", e.getMessage(), e);
            ApiResponse<List<Forecast>> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get latest forecast for a product
     */
    @GetMapping("/product/{productId}/latest")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Forecast>> getLatestForecastForProduct(@PathVariable Long productId) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching latest forecast for product ID: {}, correlationId: {}", productId, correlationId);

        try {
            Forecast forecast = forecastService.getLatestForecastForProduct(productId);

            if (forecast == null) {
                ApiResponse<Forecast> response = new ApiResponse<>(
                        false,
                        "No forecast found for product",
                        null
                );
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            ApiResponse<Forecast> response = new ApiResponse<>(
                    true,
                    "Latest forecast retrieved successfully",
                    forecast
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching latest forecast for product {}: {}", productId, e.getMessage(), e);
            ApiResponse<Forecast> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Generate forecasts for all products (ADMIN only)
     */
    @PostMapping("/generate-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> generateAllForecasts(Authentication authentication) {

        String correlationId = MDC.get("correlationId");
        String username = authentication.getName();

        logger.info("Generating forecasts for all products by user: {}, correlationId: {}", username, correlationId);

        try {
            forecastService.generateForecastsForAllProducts();

            ApiResponse<String> response = new ApiResponse<>(
                    true,
                    "Forecast generation initiated for all products",
                    "Forecasts will be generated asynchronously"
            );

            return ResponseEntity.accepted().body(response);

        } catch (Exception e) {
            logger.error("Error initiating forecast generation for all products: {}", e.getMessage(), e);
            ApiResponse<String> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Generate forecast for a specific product (ADMIN only)
     */
    @PostMapping("/product/{productId}/generate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> generateForecastForProduct(
            @PathVariable Long productId,
            Authentication authentication) {

        String correlationId = MDC.get("correlationId");
        String username = authentication.getName();

        logger.info("Triggering forecast generation for product ID: {} by user: {}, correlationId: {}",
                productId, username, correlationId);

        try {
            forecastService.generateForecastForProduct(productId);

            ApiResponse<String> response = new ApiResponse<>(
                    true,
                    "Forecast generation initiated successfully",
                    "Forecast will be generated asynchronously"
            );

            return ResponseEntity.accepted().body(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Product not found for forecast generation: {}", e.getMessage());
            ApiResponse<String> response = new ApiResponse<>(
                    false,
                    e.getMessage(),
                    null
            );
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error initiating forecast generation for product {}: {}", productId, e.getMessage(), e);
            ApiResponse<String> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get forecast accuracy metrics for a product
     */
    @GetMapping("/accuracy/product/{productId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ForecastService.ForecastAccuracy>> getForecastAccuracy(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "30") @Min(1) @Max(365) int days) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching forecast accuracy for product ID: {} over {} days, correlationId: {}",
                productId, days, correlationId);

        try {
            ForecastService.ForecastAccuracy accuracy = forecastService.calculateForecastAccuracy(productId, days);

            ApiResponse<ForecastService.ForecastAccuracy> response = new ApiResponse<>(
                    true,
                    "Forecast accuracy calculated successfully",
                    accuracy
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Invalid request for forecast accuracy: {}", e.getMessage());
            ApiResponse<ForecastService.ForecastAccuracy> response = new ApiResponse<>(
                    false,
                    e.getMessage(),
                    null
            );
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error calculating forecast accuracy for product {}: {}", productId, e.getMessage(), e);
            ApiResponse<ForecastService.ForecastAccuracy> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get forecasts for a specific product
     */
    @GetMapping("/product/{productId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<Forecast>>> getForecastsForProduct(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching forecasts for product ID: {}, limit: {}, correlationId: {}",
                productId, limit, correlationId);

        try {
            List<Forecast> forecasts = forecastService.getForecastsForProduct(productId, limit);

            ApiResponse<List<Forecast>> response = new ApiResponse<>(
                    true,
                    String.format("Found %d forecasts for product", forecasts.size()),
                    forecasts
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching forecasts for product {}: {}", productId, e.getMessage(), e);
            ApiResponse<List<Forecast>> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete forecast (ADMIN only)
     */
    @DeleteMapping("/{forecastId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteForecast(
            @PathVariable Long forecastId,
            Authentication authentication) {

        String correlationId = MDC.get("correlationId");
        String username = authentication.getName();

        logger.info("Deleting forecast ID: {} by user: {}, correlationId: {}", forecastId, username, correlationId);

        try {
            forecastService.deleteForecast(forecastId);

            ApiResponse<Void> response = new ApiResponse<>(
                    true,
                    "Forecast deleted successfully",
                    null
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Forecast deletion failed: {}", e.getMessage());
            ApiResponse<Void> response = new ApiResponse<>(
                    false,
                    e.getMessage(),
                    null
            );
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error deleting forecast {}: {}", forecastId, e.getMessage(), e);
            ApiResponse<Void> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}