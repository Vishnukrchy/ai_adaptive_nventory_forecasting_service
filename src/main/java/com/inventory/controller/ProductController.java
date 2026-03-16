package com.inventory.controller;

import com.inventory.model.dto.ProductRequest;
import com.inventory.model.dto.ProductResponse;
import com.inventory.model.dto.SalesResponse;
import com.inventory.model.response.ApiResponse;
import com.inventory.service.ProductService;
import com.inventory.service.ForecastService;
import com.inventory.service.SalesService;
import com.inventory.service.NotificationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ProductController {

    private static final Logger logger = LoggerFactory.getLogger(ProductController.class);

    @Autowired
    private ProductService productService;

    @Autowired
    private ForecastService forecastService;

    @Autowired
    private SalesService salesService;

    // Inject NotificationService
    @Autowired
    private NotificationService notificationService;

    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody ProductRequest request,
            Authentication authentication) {

        String correlationId = MDC.get("correlationId");
        String username = authentication.getName();

        logger.info("Creating product request from user: {}, correlationId: {}", username, correlationId);

        try {
            ProductResponse product = productService.createProduct(request, username);

            ApiResponse<ProductResponse> response = new ApiResponse<>(
                    true,
                    "Product created successfully",
                    product
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error creating product: {}", e.getMessage(), e);
            ApiResponse<ProductResponse> response = new ApiResponse<>(
                    false,
                    "Error creating product: " + e.getMessage(),
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get all sales with pagination
     */
    @GetMapping
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<SalesResponse>>> getAllSales(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching all sales - page: {}, size: {}, correlationId: {}", page, size, correlationId);

        try {
            Sort sort = sortDir.equalsIgnoreCase("desc") ?
                    Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
            Pageable pageable = PageRequest.of(page, size, sort);

            Page<SalesResponse> sales = salesService.getAllSales(pageable);

            ApiResponse<Page<SalesResponse>> response = new ApiResponse<>(
                    true,
                    "Sales retrieved successfully",
                    sales
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching all sales: {}", e.getMessage(), e);
            ApiResponse<Page<SalesResponse>> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get sales summary for a product
     */
    @GetMapping("/summary/product/{productId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalesService.SalesSummary>> getSalesSummary(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "30") int days) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching sales summary for product ID: {} over {} days, correlationId: {}",
                productId, days, correlationId);

        try {
            if (days <= 0 || days > 365) {
                ApiResponse<SalesService.SalesSummary> response = new ApiResponse<>(
                        false,
                        "Days must be between 1 and 365",
                        null
                );
                return ResponseEntity.badRequest().body(response);
            }

            SalesService.SalesSummary summary = salesService.getSalesSummaryForProduct(productId, days);

            ApiResponse<SalesService.SalesSummary> response = new ApiResponse<>(
                    true,
                    "Sales summary retrieved successfully",
                    summary
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching sales summary for product {}: {}", productId, e.getMessage(), e);
            ApiResponse<SalesService.SalesSummary> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete sale (ADMIN only) - for corrections
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSale(
            @PathVariable Long id,
            Authentication authentication) {

        String correlationId = MDC.get("correlationId");
        String username = authentication.getName();

        logger.info("Deleting sale ID: {} by user: {}, correlationId: {}", id, username, correlationId);

        try {
            salesService.deleteSale(id, username);

            ApiResponse<Void> response = new ApiResponse<>(
                    true,
                    "Sale deleted successfully",
                    null
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Sale deletion failed: {}", e.getMessage());
            ApiResponse<Void> response = new ApiResponse<>(
                    false,
                    e.getMessage(),
                    null
            );
            return ResponseEntity.notFound().build();

        } catch (Exception e) {
            logger.error("Error deleting sale {}: {}", id, e.getMessage(), e);
            ApiResponse<Void> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Endpoint to send a notification to a user.
     * Example request body: { "recipient": "user@example.com", "message": "Hello!" }
     */
    @PostMapping("/notify")
    public ResponseEntity<String> sendNotification(@RequestBody NotificationRequest notificationRequest) {
        // Use the NotificationService to send the notification
        notificationService.sendNotification(notificationRequest.getRecipient(), notificationRequest.getMessage());
        return ResponseEntity.ok("Notification sent to " + notificationRequest.getRecipient());
    }

    // DTO for notification requests
    public static class NotificationRequest {
        private String recipient;
        private String message;

        // Getters and setters
        public String getRecipient() { return recipient; }
        public void setRecipient(String recipient) { this.recipient = recipient; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}