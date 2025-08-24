package com.inventory.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "suppliers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    @NotBlank(message = "Supplier name is required")
    @Size(max = 100, message = "Supplier name must be less than 100 characters")
    private String name;

    @Column(name = "contact_person")
    @Size(max = 100, message = "Contact person name must be less than 100 characters")
    private String contactPerson;

    @Column(name = "contact_email")
    @Email(message = "Invalid email format")
    @Size(max = 100, message = "Email must be less than 100 characters")
    private String contactEmail;

    @Column(name = "contact_phone")
    @Size(max = 20, message = "Phone number must be less than 20 characters")
    private String contactPhone;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(name = "lead_time_days", nullable = false)
    @Min(value = 1, message = "Lead time must be at least 1 day")
    @Max(value = 365, message = "Lead time cannot exceed 365 days")
    private Integer leadTimeDays = 7;

    @Column(name = "minimum_order_amount", precision = 10, scale = 2)
    @DecimalMin(value = "0.0", message = "Minimum order amount must be positive")
    private BigDecimal minimumOrderAmount = BigDecimal.ZERO;

    @Column(name = "reliability_score", precision = 3, scale = 2)
    @DecimalMin(value = "0.0", message = "Reliability score must be between 0 and 5")
    @DecimalMax(value = "5.0", message = "Reliability score must be between 0 and 5")
    private BigDecimal reliabilityScore = BigDecimal.valueOf(3.0);

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Relationships
    @OneToMany(mappedBy = "supplier", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PurchaseOrder> purchaseOrders;

    @OneToMany(mappedBy = "supplier", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Product> products;
}