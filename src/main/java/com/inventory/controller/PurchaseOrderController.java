package com.inventory.controller;

import com.inventory.model.entity.PurchaseOrder;
import com.inventory.model.response.ApiResponse;
import com.inventory.service.PurchaseOrderService;
import com.inventory.service.PurchaseOrderService.PurchaseOrderItemRequest;
import com.inventory.service.PurchaseOrderService.ReceiveItemRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
@Slf4j
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @PostMapping("/manual")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<PurchaseOrder>> createManualPurchaseOrder(
            @Valid @RequestBody CreateManualOrderRequest request) {
        try {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();

            PurchaseOrder order = purchaseOrderService.createManualPurchaseOrder(
                    request.getSupplierId(),
                    request.getItems(),
                    username
            );

            return ResponseEntity.ok(ApiResponse.success(order, "Manual purchase order created successfully"));

        } catch (Exception e) {
            log.error("Error creating manual purchase order", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to create purchase order: " + e.getMessage()));
        }
    }

    @PostMapping("/generate-automatic")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> generateAutomaticOrders() {
        try {
            purchaseOrderService.generateAutomaticPurchaseOrders();
            return ResponseEntity.ok(ApiResponse.success("Automatic purchase order generation initiated",
                    "Process started successfully"));

        } catch (Exception e) {
            log.error("Error generating automatic purchase orders", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to generate automatic orders: " + e.getMessage()));
        }
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<PurchaseOrder>> receivePurchaseOrder(
            @PathVariable Long id,
            @Valid @RequestBody ReceiveOrderRequest request) {
        try {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();

            PurchaseOrder order = purchaseOrderService.receivePurchaseOrder(
                    id,
                    request.getReceivedItems(),
                    username
            );

            return ResponseEntity.ok(ApiResponse.success(order, "Purchase order received successfully"));

        } catch (Exception e) {
            log.error("Error receiving purchase order", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to receive purchase order: " + e.getMessage()));
        }
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<PurchaseOrder>> cancelPurchaseOrder(
            @PathVariable Long id,
            @Valid @RequestBody CancelOrderRequest request) {
        try {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();

            PurchaseOrder order = purchaseOrderService.cancelPurchaseOrder(
                    id,
                    request.getReason(),
                    username
            );

            return ResponseEntity.ok(ApiResponse.success(order, "Purchase order cancelled successfully"));

        } catch (Exception e) {
            log.error("Error cancelling purchase order", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to cancel purchase order: " + e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<PurchaseOrder>>> getAllPurchaseOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "orderedDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        try {
            Sort sort = sortDir.equalsIgnoreCase("desc") ?
                    Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();

            Pageable pageable = PageRequest.of(page, size, sort);
            Page<PurchaseOrder> orders = purchaseOrderService.getAllPurchaseOrders(pageable);

            return ResponseEntity.ok(ApiResponse.success(orders, "Purchase orders retrieved successfully"));

        } catch (Exception e) {
            log.error("Error retrieving purchase orders", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to retrieve purchase orders: " + e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PurchaseOrder>> getPurchaseOrderById(@PathVariable Long id) {
        try {
            return purchaseOrderService.getPurchaseOrderById(id)
                    .map(order -> ResponseEntity.ok(ApiResponse.success(order, "Purchase order retrieved successfully")))
                    .orElse(ResponseEntity.notFound().build());

        } catch (Exception e) {
            log.error("Error retrieving purchase order by ID", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to retrieve purchase order: " + e.getMessage()));
        }
    }

    @GetMapping("/order-number/{orderNumber}")
    public ResponseEntity<ApiResponse<PurchaseOrder>> getPurchaseOrderByNumber(@PathVariable String orderNumber) {
        try {
            return purchaseOrderService.getPurchaseOrderByNumber(orderNumber)
                    .map(order -> ResponseEntity.ok(ApiResponse.success(order, "Purchase order retrieved successfully")))
                    .orElse(ResponseEntity.notFound().build());

        } catch (Exception e) {
            log.error("Error retrieving purchase order by order number", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to retrieve purchase order: " + e.getMessage()));
        }
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<List<PurchaseOrder>>> getPurchaseOrdersByStatus(
            @PathVariable String status) {
        try {
            PurchaseOrder.OrderStatus orderStatus = PurchaseOrder.OrderStatus.valueOf(status.toUpperCase());
            List<PurchaseOrder> orders = purchaseOrderService.getPurchaseOrdersByStatus(orderStatus);

            return ResponseEntity.ok(ApiResponse.success(orders, "Purchase orders retrieved successfully"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Invalid order status: " + status));
        } catch (Exception e) {
            log.error("Error retrieving purchase orders by status", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to retrieve purchase orders: " + e.getMessage()));
        }
    }

    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<List<PurchaseOrder>>> getPendingOrders() {
        try {
            List<PurchaseOrder> orders = purchaseOrderService.getPendingOrders();
            return ResponseEntity.ok(ApiResponse.success(orders, "Pending orders retrieved successfully"));

        } catch (Exception e) {
            log.error("Error retrieving pending orders", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to retrieve pending orders: " + e.getMessage()));
        }
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<List<PurchaseOrder>>> getOverdueOrders() {
        try {
            List<PurchaseOrder> orders = purchaseOrderService.getOverdueOrders();
            return ResponseEntity.ok(ApiResponse.success(orders, "Overdue orders retrieved successfully"));

        } catch (Exception e) {
            log.error("Error retrieving overdue orders", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to retrieve overdue orders: " + e.getMessage()));
        }
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<PurchaseOrder>>> searchOrders(
            @RequestParam String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<PurchaseOrder> orders = purchaseOrderService.searchOrders(searchTerm, pageable);

            return ResponseEntity.ok(ApiResponse.success(orders, "Search results retrieved successfully"));

        } catch (Exception e) {
            log.error("Error searching purchase orders", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to search purchase orders: " + e.getMessage()));
        }
    }

    // Request DTOs
    public static class CreateManualOrderRequest {
        private Long supplierId;
        private List<PurchaseOrderItemRequest> items;

        // Constructors, getters, setters
        public CreateManualOrderRequest() {}

        public Long getSupplierId() { return supplierId; }
        public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
        public List<PurchaseOrderItemRequest> getItems() { return items; }
        public void setItems(List<PurchaseOrderItemRequest> items) { this.items = items; }
    }

    public static class ReceiveOrderRequest {
        private List<ReceiveItemRequest> receivedItems;

        // Constructors, getters, setters
        public ReceiveOrderRequest() {}

        public List<ReceiveItemRequest> getReceivedItems() { return receivedItems; }
        public void setReceivedItems(List<ReceiveItemRequest> receivedItems) { this.receivedItems = receivedItems; }
    }

    public static class CancelOrderRequest {
        private String reason;

        // Constructors, getters, setters
        public CancelOrderRequest() {}

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}