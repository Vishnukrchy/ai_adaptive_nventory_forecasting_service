package com.inventory.controller;

import com.inventory.model.dto.SalesRequest;
import com.inventory.model.dto.SalesResponse;
import com.inventory.model.response.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import com.inventory.service.SalesService;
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

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sales")
public class SalesController {
    private static final Logger logger = LoggerFactory.getLogger(SalesController.class);
    private final SalesService salesService;

    @Autowired
    public SalesController(SalesService salesService) {
        this.salesService = salesService;
    }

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

    @PostMapping
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalesResponse>> recordSale(
            @Valid @RequestBody SalesRequest request,
            Authentication authentication) {

        String correlationId = MDC.get("correlationId");
        logger.info("Recording sale - correlationId: {}", correlationId);

        try {
            SalesResponse sale = salesService.recordSale(request, authentication.getName());

            ApiResponse<SalesResponse> response = new ApiResponse<>(
                    true,
                    "Sale recorded successfully",
                    sale
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error recording sale: {}", e.getMessage(), e);
            ApiResponse<SalesResponse> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/product/{productId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SalesResponse>>> getSalesByProduct(
            @PathVariable Long productId) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching sales for product ID: {}, correlationId: {}", productId, correlationId);

        try {
            List<SalesResponse> sales = salesService.getSalesByProduct(productId);

            ApiResponse<List<SalesResponse>> response = new ApiResponse<>(
                    true,
                    "Sales retrieved successfully",
                    sales
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching sales for product {}: {}", productId, e.getMessage(), e);
            ApiResponse<List<SalesResponse>> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/date-range")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SalesResponse>>> getSalesByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {

        String correlationId = MDC.get("correlationId");
        logger.info("Fetching sales between {} and {}, correlationId: {}", startDate, endDate, correlationId);

        try {
            List<SalesResponse> sales = salesService.getSalesByDateRange(startDate, endDate);

            ApiResponse<List<SalesResponse>> response = new ApiResponse<>(
                    true,
                    "Sales retrieved successfully",
                    sales
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching sales between {} and {}: {}", startDate, endDate, e.getMessage(), e);
            ApiResponse<List<SalesResponse>> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @DeleteMapping("/{saleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> deleteSale(
            @PathVariable Long saleId,
            Authentication authentication) {

        String correlationId = MDC.get("correlationId");
        logger.info("Deleting sale with ID: {}, correlationId: {}", saleId, correlationId);

        try {
            salesService.deleteSale(saleId, authentication.getName());

            ApiResponse<String> response = new ApiResponse<>(
                    true,
                    "Sale deleted successfully",
                    ""
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error deleting sale with ID {}: {}", saleId, e.getMessage(), e);
            ApiResponse<String> response = new ApiResponse<>(
                    false,
                    "Internal server error",
                    ""
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

}