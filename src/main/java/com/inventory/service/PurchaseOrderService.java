package com.inventory.service;
import com.inventory.model.entity.*;
import com.inventory.model.dto.ProductDTO;
import com.inventory.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final ForecastRepository forecastRepository;
    private final AuditLogService auditLogService;

    // Generate purchase orders automatically based on stock levels and forecasts
    @Scheduled(cron = "0 0 8 * * ?") // Run daily at 8 AM
    @Async
    public void generateAutomaticPurchaseOrders() {
        log.info("Starting automatic purchase order generation");

        List<PurchaseOrder> generatedOrders = null;
        try {
            List<Product> lowStockProducts = productRepository.findLowStockProducts();
            generatedOrders = new ArrayList<>();

            for (Product product : lowStockProducts) {
                if (shouldCreatePurchaseOrder(product)) {
                    PurchaseOrder order = createAutomaticPurchaseOrder(product);
                    if (order != null) {
                        generatedOrders.add(order);
                    }
                }
            }

            log.info("Generated {} automatic purchase orders", generatedOrders.size());
            auditLogService.logEvent(
                    null,
                    "PURCHASE_ORDER_GENERATION_COMPLETED",
                    "PURCHASE_ORDER_SERVICE",
                    String.format("Generated %d automatic purchase orders", generatedOrders.size()),
                    UUID.randomUUID().toString()
            );

        } catch (Exception e) {
            log.error("Error in automatic purchase order generation", e);
            auditLogService.logEvent(
                    null,
                    "PURCHASE_ORDER_GENERATION_ERROR",
                    "PURCHASE_ORDER_SERVICE",
                    "Error in automatic purchase order generation: " + e.getMessage(),
                    UUID.randomUUID().toString()
            );
        }
    }

    public PurchaseOrder createAutomaticPurchaseOrder(Product product) {
        try {
            // Check if there's already a pending order for this product
            List<PurchaseOrderItem> pendingItems = purchaseOrderItemRepository
                    .findPendingItemsByProduct(product.getId());

            if (!pendingItems.isEmpty()) {
                log.info("Skipping automatic order for product {} - pending order exists", product.getName());
                return null;
            }

            // Find the best supplier for this product
            List<Supplier> suppliers = supplierRepository.findBestSuppliersForProduct(product.getId());
            if (suppliers.isEmpty()) {
                log.warn("No suppliers found for product: {}", product.getName());
                return null;
            }

            Supplier bestSupplier = suppliers.get(0);

            // Calculate order quantity based on reorder point and forecast
            Integer orderQuantity = calculateOptimalOrderQuantity(product);

            if (orderQuantity <= 0) {
                log.warn("Invalid order quantity calculated for product: {}", product.getName());
                return null;
            }

            // Create purchase order
            PurchaseOrder purchaseOrder = new PurchaseOrder();
            purchaseOrder.setOrderNumber(generateOrderNumber());
            purchaseOrder.setSupplier(bestSupplier);
            purchaseOrder.setStatus(PurchaseOrder.OrderStatus.PENDING);
            purchaseOrder.setOrderType(PurchaseOrder.OrderType.AUTOMATIC);
            purchaseOrder.setOrderedDate(LocalDateTime.now());
            purchaseOrder.setExpectedDeliveryDate(
                    LocalDateTime.now().plusDays(bestSupplier.getLeadTimeDays())
            );
            purchaseOrder.setCreatedBy("SYSTEM");

            // Create and add order item
            PurchaseOrderItem orderItem = PurchaseOrderItem.builder()
                    .purchaseOrder(purchaseOrder)
                    .product(product)
                    .quantityOrdered(orderQuantity)
                    .unitPrice(product.getCostPrice())
                    .build();
            
            // Calculate line total
            orderItem.setLineTotal(orderItem.getUnitPrice().multiply(BigDecimal.valueOf(orderQuantity)));
            
            // Add item to purchase order
            if (purchaseOrder.getItems() == null) {
                purchaseOrder.setItems(new ArrayList<>());
            }
            purchaseOrder.getItems().add(orderItem);
            
            // Calculate total amount
            BigDecimal totalAmount = purchaseOrder.getItems().stream()
                    .map(PurchaseOrderItem::getLineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            purchaseOrder.setTotalAmount(totalAmount);

            // Save the order
            PurchaseOrder savedOrder = purchaseOrderRepository.save(purchaseOrder);

            log.info("Created automatic purchase order {} for product {} with quantity {}",
                    savedOrder.getOrderNumber(), product.getName(), orderQuantity);

            auditLogService.logEvent(
                    null, // userId
                    "AUTO_PURCHASE_ORDER_CREATED", // eventType
                    "PURCHASE_ORDER_SERVICE", // endpoint
                    String.format("Created automatic purchase order %s for product %s (Qty: %d)", 
                            savedOrder.getOrderNumber(), product.getName(), orderQuantity), // details
                    String.valueOf(savedOrder.getId()) // correlationId
            );

            return savedOrder;

        } catch (Exception e) {
            log.error("Error creating automatic purchase order for product: {}", product.getName(), e);
            return null;
        }
    }

    public PurchaseOrder createManualPurchaseOrder(Long supplierId, List<PurchaseOrderItemRequest> items, String createdBy) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new RuntimeException("Supplier not found"));

        PurchaseOrder purchaseOrder = new PurchaseOrder();
        purchaseOrder.setOrderNumber(generateOrderNumber());
        purchaseOrder.setSupplier(supplier);
        purchaseOrder.setStatus(PurchaseOrder.OrderStatus.PENDING);
        purchaseOrder.setOrderType(PurchaseOrder.OrderType.MANUAL);
        purchaseOrder.setOrderedDate(LocalDateTime.now());
        purchaseOrder.setExpectedDeliveryDate(
                LocalDateTime.now().plusDays(supplier.getLeadTimeDays())
        );
        purchaseOrder.setCreatedBy(createdBy);

        List<PurchaseOrderItem> orderItems = new ArrayList<>();
        for (PurchaseOrderItemRequest itemRequest : items) {
            Product product = productRepository.findById(itemRequest.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            PurchaseOrderItem orderItem = PurchaseOrderItem.builder()
                    .purchaseOrder(purchaseOrder)
                    .product(product)
                    .quantityOrdered(itemRequest.getQuantity())
                    .unitPrice(itemRequest.getUnitPrice())
                    .build();
            
            // Calculate line total
            orderItem.setLineTotal(orderItem.getUnitPrice()
                    .multiply(BigDecimal.valueOf(orderItem.getQuantityOrdered())));
            
            orderItems.add(orderItem);
        }

        purchaseOrder.setItems(orderItems);
        
        // Calculate total amount
        BigDecimal totalAmount = orderItems.stream()
                .map(PurchaseOrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        purchaseOrder.setTotalAmount(totalAmount);

        PurchaseOrder savedOrder = purchaseOrderRepository.save(purchaseOrder);

        auditLogService.logEvent(
                createdBy != null ? Long.parseLong(createdBy) : null, // userId
                "MANUAL_PURCHASE_ORDER_CREATED", // eventType
                "PURCHASE_ORDER_SERVICE", // endpoint
                "Created manual purchase order " + savedOrder.getOrderNumber(), // details
                String.valueOf(savedOrder.getId()) // correlationId
        );

        return savedOrder;
    }

    public PurchaseOrder receivePurchaseOrder(Long orderId, List<ReceiveItemRequest> receivedItems, String receivedBy) {
        PurchaseOrder order = purchaseOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Purchase order not found"));

        if (order.getStatus() == PurchaseOrder.OrderStatus.RECEIVED ||
                order.getStatus() == PurchaseOrder.OrderStatus.CANCELLED) {
            throw new RuntimeException("Cannot receive completed or cancelled order");
        }

        boolean allItemsReceived = true;
        boolean anyItemReceived = false;

        for (ReceiveItemRequest receiveRequest : receivedItems) {
            PurchaseOrderItem item = order.getOrderItems().stream()
                    .filter(oi -> oi.getId().equals(receiveRequest.getItemId()))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Order item not found"));

            int newQuantityReceived = item.getQuantityReceived() + receiveRequest.getQuantityReceived();

            if (newQuantityReceived > item.getQuantityOrdered()) {
                throw new RuntimeException("Cannot receive more than ordered quantity");
            }

            item.setQuantityReceived(newQuantityReceived);

            // Update product stock
            Product product = item.getProduct();
            product.setCurrentStock(product.getCurrentStock() + receiveRequest.getQuantityReceived());
            productRepository.save(product);

            if (!item.isFullyReceived()) {
                allItemsReceived = false;
            }

            if (receiveRequest.getQuantityReceived() > 0) {
                anyItemReceived = true;
            }
        }

        // Update order status
        if (allItemsReceived) {
            order.setStatus(PurchaseOrder.OrderStatus.RECEIVED);
            order.setReceivedDate(LocalDateTime.now());
        } else if (anyItemReceived) {
            order.setStatus(PurchaseOrder.OrderStatus.PARTIALLY_RECEIVED);
        }

        PurchaseOrder savedOrder = purchaseOrderRepository.save(order);

        auditLogService.logEvent(
                receivedBy != null ? Long.parseLong(receivedBy) : null, // userId
                "PURCHASE_ORDER_RECEIVED", // eventType
                "PURCHASE_ORDER_SERVICE", // endpoint
                String.format("Received items for purchase order %s - Status: %s", 
                        savedOrder.getOrderNumber(), savedOrder.getStatus()), // details
                String.valueOf(savedOrder.getId()) // correlationId
        );

        return savedOrder;
    }

    public PurchaseOrder cancelPurchaseOrder(Long orderId, String reason, String cancelledBy) {
        PurchaseOrder order = purchaseOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Purchase order not found"));

        if (!order.canBeModified()) {
            throw new RuntimeException("Cannot cancel order in current status");
        }

        order.setStatus(PurchaseOrder.OrderStatus.CANCELLED);
        order.setCancelledDate(LocalDateTime.now());
        order.setCancellationReason(reason);

        PurchaseOrder savedOrder = purchaseOrderRepository.save(order);

        auditLogService.logEvent(
                cancelledBy != null ? Long.parseLong(cancelledBy) : null, // userId
                "PURCHASE_ORDER_CANCELLED", // eventType
                "PURCHASE_ORDER_SERVICE", // endpoint
                String.format("Cancelled purchase order %s - Reason: %s", 
                        savedOrder.getOrderNumber(), reason), // details
                String.valueOf(savedOrder.getId()) // correlationId
        );

        return savedOrder;
    }

    private boolean shouldCreatePurchaseOrder(Product product) {
        // Check if current stock is below reorder point
        if (product.getCurrentStock() > product.getReorderPoint()) {
            return false;
        }

        // Check pending quantity (already ordered but not received)
        Integer pendingQuantity = purchaseOrderItemRepository
                .calculatePendingQuantityByProduct(product.getId());

        // If pending quantity + current stock >= reorder point, don't order
        return (product.getCurrentStock() + pendingQuantity) < product.getReorderPoint();
    }

    private Integer calculateOptimalOrderQuantity(Product product) {
        // Base quantity from reorder quantity
        Integer baseQuantity = product.getReorderQuantity();

        // Get latest forecast to adjust quantity
        Optional<Forecast> latestForecast = forecastRepository
                .findLatestForecastByProduct(product.getId());

        if (latestForecast.isPresent()) {
            Forecast forecast = latestForecast.get();

            // If forecast confidence is high and predicted demand is significantly different,
            // adjust the order quantity
            if (forecast.getConfidenceLevel() > 0.7) {
                double forecastMultiplier = Math.max(0.5, Math.min(2.0,
                        forecast.getPredictedDemand().doubleValue() / baseQuantity));
                baseQuantity = (int) Math.round(baseQuantity * forecastMultiplier);
            }
        }

        // Ensure minimum order quantity
        return Math.max(1, baseQuantity);
    }

    private String generateOrderNumber() {
        Integer maxSequence = purchaseOrderRepository.findMaxOrderSequence();
        return "PO-" + String.format("%06d", (maxSequence != null ? maxSequence : 0) + 1);
    }

    // Query methods
    @Transactional(readOnly = true)
    public List<PurchaseOrder> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<PurchaseOrder> getAllPurchaseOrders(Pageable pageable) {
        return purchaseOrderRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Optional<PurchaseOrder> getPurchaseOrderById(Long id) {
        return purchaseOrderRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<PurchaseOrder> getPurchaseOrderByNumber(String orderNumber) {
        return purchaseOrderRepository.findByOrderNumber(orderNumber);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> getPurchaseOrdersByStatus(PurchaseOrder.OrderStatus status) {
        return purchaseOrderRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> getPendingOrders() {
        return purchaseOrderRepository.findPendingOrders();
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> getOverdueOrders() {
        return purchaseOrderRepository.findOverdueOrders(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public Page<PurchaseOrder> searchOrders(String searchTerm, Pageable pageable) {
        return purchaseOrderRepository.searchOrders(searchTerm, pageable);
    }

    // DTOs for request/response
    public static class PurchaseOrderItemRequest {
        private Long productId;
        private Integer quantity;
        private BigDecimal unitPrice;

        // Constructors, getters, setters
        public PurchaseOrderItemRequest() {}

        public PurchaseOrderItemRequest(Long productId, Integer quantity, BigDecimal unitPrice) {
            this.productId = productId;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    }

    public static class ReceiveItemRequest {
        private Long itemId;
        private Integer quantityReceived;

        // Constructors, getters, setters
        public ReceiveItemRequest() {}

        public ReceiveItemRequest(Long itemId, Integer quantityReceived) {
            this.itemId = itemId;
            this.quantityReceived = quantityReceived;
        }

        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public Integer getQuantityReceived() { return quantityReceived; }
        public void setQuantityReceived(Integer quantityReceived) { this.quantityReceived = quantityReceived; }
    }
}