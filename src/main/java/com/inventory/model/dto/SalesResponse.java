package com.inventory.model.dto;

import com.inventory.model.entity.Sales;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SalesResponse {
    private Long id;
    private Long productId;
    private String productName;
    private Integer quantitySold;
    private BigDecimal salePrice;
    private BigDecimal totalAmount;
    private LocalDateTime saleDate;
    private String customerName;
    private String location;
    private String notes;
    private LocalDateTime createdAt;

    // Constructors
    public SalesResponse() {}

    public SalesResponse(Sales sales) {
        this.id = sales.getId();
        this.productId = sales.getProduct().getId();
        this.productName = sales.getProduct().getName();
        this.quantitySold = sales.getQuantity();
        this.salePrice = sales.getUnitPrice();
        this.totalAmount = sales.getTotalAmount();
        this.saleDate = sales.getSaleDate().atStartOfDay();
        this.customerName = sales.getCustomerName();
        this.location = sales.getLocation();
        this.notes = sales.getNotes();
        this.createdAt = sales.getCreatedAt();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public Integer getQuantitySold() { return quantitySold; }
    public void setQuantitySold(Integer quantitySold) { this.quantitySold = quantitySold; }

    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public LocalDateTime getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDateTime saleDate) { this.saleDate = saleDate; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}