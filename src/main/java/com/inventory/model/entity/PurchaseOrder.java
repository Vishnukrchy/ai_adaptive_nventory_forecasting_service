package com.inventory.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "purchase_orders",
        indexes = {
                @Index(name = "idx_po_product_id", columnList = "product_id"),
                @Index(name = "idx_po_order_date", columnList = "order_date"),
                @Index(name = "idx_po_status", columnList = "status"),
                @Index(name = "idx_po_expected_arrival", columnList = "expected_arrival_date"),
                @Index(name = "idx_po_product_status", columnList = "product_id, status")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Product is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_purchase_order_product"))
    private Product product;

    @NotNull(message = "Order date is required")
    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @NotNull(message = "Quantity ordered is required")
    @Min(value = 1, message = "Quantity ordered must be at least 1")
    @Column(name = "quantity_ordered", nullable = false)
    private Integer quantityOrdered;

    @Column(name = "quantity_received")
    @Builder.Default
    private Integer quantityReceived = 0;

    @NotNull(message = "Expected arrival date is required")
    @Column(name = "expected_arrival_date", nullable = false)
    private LocalDate expectedArrivalDate;

    @Column(name = "actual_arrival_date")
    private LocalDate actualArrivalDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private OrderStatus status = OrderStatus.PENDING;

    @DecimalMin(value = "0.0", inclusive = false, message = "Unit cost must be positive")
    @Column(name = "unit_cost", precision = 10, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "total_cost", precision = 12, scale = 2)
    private BigDecimal totalCost;

    @Column(name = "supplier_name", length = 100)
    private String supplierName;

    @Column(name = "supplier_contact", length = 100)
    private String supplierContact;

    @Column(name = "supplier_reference", length = 50)
    private String supplierReference;

    @Column(name = "order_reference", length = 50)
    private String orderReference;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "received_by")
    private Long receivedBy;

    @Column(name = "correlation_id", length = 36)
    private String correlationId;

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (totalCost == null && unitCost != null && quantityOrdered != null) {
            totalCost = unitCost.multiply(BigDecimal.valueOf(quantityOrdered));
        }
    }

    public enum OrderStatus {
        PENDING,
        ORDERED,
        SHIPPED,
        PARTIALLY_RECEIVED,
        RECEIVED,
        CANCELLED
    }

    // Business methods
    public void markAsReceived(Integer receivedQuantity, Long receivedBy) {
        this.quantityReceived += receivedQuantity;
        this.receivedBy = receivedBy;
        this.actualArrivalDate = LocalDate.now();
        this.updatedAt = LocalDateTime.now();

        if (this.quantityReceived.equals(this.quantityOrdered)) {
            this.status = OrderStatus.RECEIVED;
        } else if (this.quantityReceived > 0) {
            this.status = OrderStatus.PARTIALLY_RECEIVED;
        }
    }

    public void updateStatus(OrderStatus newStatus, Long updatedBy) {
        this.status = newStatus;
        this.updatedBy = updatedBy;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isOverdue() {
        return status != OrderStatus.RECEIVED &&
                status != OrderStatus.CANCELLED &&
                LocalDate.now().isAfter(expectedArrivalDate);
    }

    public boolean isFullyReceived() {
        return quantityReceived.equals(quantityOrdered);
    }

    public Integer getRemainingQuantity() {
        return quantityOrdered - quantityReceived;
    }

    public BigDecimal calculateTotalCost() {
        if (unitCost != null && quantityOrdered != null) {
            return unitCost.multiply(BigDecimal.valueOf(quantityOrdered));
        }
        return BigDecimal.ZERO;
    }
}
