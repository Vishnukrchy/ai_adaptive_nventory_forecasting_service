package com.inventory.model.entity;

import com.inventory.model.entity.Product;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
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
@Table(name = "forecasts",
        indexes = {
                @Index(name = "idx_forecast_product_id", columnList = "product_id"),
                @Index(name = "idx_forecast_forecast_date", columnList = "forecast_date"),
                @Index(name = "idx_forecast_created_at", columnList = "created_at"),
                @Index(name = "idx_forecast_product_date", columnList = "product_id, forecast_date")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Forecast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Product is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, foreignKey = @ForeignKey(name = "fk_forecast_product"))
    private Product product;

    @NotNull(message = "Forecast date is required")
    @Column(name = "forecast_date", nullable = false)
    private LocalDate forecastDate;

    @NotNull(message = "Predicted demand is required")
    @Min(value = 0, message = "Predicted demand cannot be negative")
    @Column(name = "predicted_demand", nullable = false)
    private Integer predictedDemand;

    @DecimalMin(value = "0.0", message = "Confidence level cannot be negative")
    @DecimalMax(value = "1.0", message = "Confidence level cannot exceed 1.0")
    @Column(name = "confidence_level", precision = 3, scale = 2)
    @Builder.Default
    private BigDecimal confidenceLevel = BigDecimal.valueOf(0.5);

    @Enumerated(EnumType.STRING)
    @Column(name = "forecast_method", nullable = false, length = 20)
    @Builder.Default
    private ForecastMethod forecastMethod = ForecastMethod.MOVING_AVERAGE;

    @Column(name = "algorithm_parameters", length = 500)
    private String algorithmParameters;

    @Column(name = "seasonal_adjustment", precision = 5, scale = 2)
    private BigDecimal seasonalAdjustment;

    @Column(name = "trend_factor", precision = 5, scale = 2)
    private BigDecimal trendFactor;

    @Min(value = 1, message = "Days analyzed must be at least 1")
    @Column(name = "days_analyzed")
    private Integer daysAnalyzed;

    @Column(name = "actual_demand")
    private Integer actualDemand;

    @Column(name = "accuracy_score", precision = 5, scale = 2)
    private BigDecimal accuracyScore;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "correlation_id", length = 36)
    private String correlationId;

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum ForecastMethod {
        MOVING_AVERAGE,
        EXPONENTIAL_SMOOTHING,
        SEASONAL_DECOMPOSITION,
        LINEAR_REGRESSION,
        ARIMA
    }

    // Business methods
    public void updateActualDemand(Integer actualDemand) {
        this.actualDemand = actualDemand;
        calculateAccuracy();
        this.updatedAt = LocalDateTime.now();
    }

    public void calculateAccuracy() {
        if (actualDemand != null && predictedDemand != null) {
            if (predictedDemand == 0 && actualDemand == 0) {
                accuracyScore = BigDecimal.ONE;
            } else if (predictedDemand == 0) {
                accuracyScore = BigDecimal.ZERO;
            } else {
                double error = Math.abs(actualDemand - predictedDemand);
                double accuracy = Math.max(0, 1 - (error / Math.max(actualDemand, predictedDemand)));
                accuracyScore = BigDecimal.valueOf(accuracy).setScale(2, java.math.RoundingMode.HALF_UP);
            }
        }
    }

    public boolean isHighConfidence() {
        return confidenceLevel.compareTo(BigDecimal.valueOf(0.7)) >= 0;
    }

    public boolean isAccurate() {
        return accuracyScore != null && accuracyScore.compareTo(BigDecimal.valueOf(0.8)) >= 0;
    }
}