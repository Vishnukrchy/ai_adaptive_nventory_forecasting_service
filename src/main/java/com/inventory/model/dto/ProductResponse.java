package com.inventory.model.dto;

import com.inventory.model.entity.Forecast;
import com.inventory.model.entity.Product;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ProductResponse {
    private Long id;
    private String name;
    private String category;
    private Integer currentStock;
    private Integer reorderThreshold;
    private Integer leadTimeDays;
    private String description;
    private BigDecimal unitPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ForecastData> latestForecasts;
    private boolean needsReorder;

    // Nested class for forecast data
    public static class ForecastData {
        private Long id;
        private @NotNull(message = "Predicted demand is required")
        @Min(value = 0, message = "Predicted demand cannot be negative") Integer predictedDemand;
        private String period;
        private LocalDateTime createdAt;
        private String algorithm;

        // Constructors
        public ForecastData() {}

        public ForecastData(Forecast forecast) {
            this.id = forecast.getId();
            this.predictedDemand = forecast.getPredictedDemand();
            this.period = forecast.getPeriod();
            this.createdAt = forecast.getCreatedAt();
            this.algorithm = forecast.getAlgorithm();
        }

        // Getters and Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public @jakarta.validation.constraints.NotNull(message = "Predicted demand is required") @jakarta.validation.constraints.Min(value = 0, message = "Predicted demand cannot be negative") Integer getPredictedDemand() { return predictedDemand; }
        public void setPredictedDemand(@jakarta.validation.constraints.NotNull(message = "Predicted demand is required") @jakarta.validation.constraints.Min(value = 0, message = "Predicted demand cannot be negative") Integer predictedDemand) { this.predictedDemand = predictedDemand; }

        public String getPeriod() { return period; }
        public void setPeriod(String period) { this.period = period; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

        public String getAlgorithm() { return algorithm; }
        public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }
    }

    // Constructors
    public ProductResponse() {}

    public ProductResponse(Product product) {
        this.id = product.getId();
        this.name = product.getName();
        this.category = product.getCategory();
        this.currentStock = product.getCurrentStock();
        this.reorderThreshold = product.getReorderThreshold();
        this.leadTimeDays = product.getLeadTimeDays();
        this.description = product.getDescription();
        this.unitPrice = product.getUnitPrice();
        this.createdAt = product.getCreatedAt();
        this.updatedAt = product.getUpdatedAt();
        this.needsReorder = product.getCurrentStock() <= product.getReorderThreshold();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Integer getCurrentStock() { return currentStock; }
    public void setCurrentStock(Integer currentStock) { this.currentStock = currentStock; }

    public Integer getReorderThreshold() { return reorderThreshold; }
    public void setReorderThreshold(Integer reorderThreshold) { this.reorderThreshold = reorderThreshold; }

    public Integer getLeadTimeDays() { return leadTimeDays; }
    public void setLeadTimeDays(Integer leadTimeDays) { this.leadTimeDays = leadTimeDays; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<ForecastData> getLatestForecasts() { return latestForecasts; }
    public void setLatestForecasts(List<ForecastData> latestForecasts) { this.latestForecasts = latestForecasts; }

    public boolean isNeedsReorder() { return needsReorder; }
    public void setNeedsReorder(boolean needsReorder) { this.needsReorder = needsReorder; }
}