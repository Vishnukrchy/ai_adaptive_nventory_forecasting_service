package com.inventory.service;

import com.inventory.model.entity.Forecast;
import com.inventory.model.entity.Product;
import com.inventory.model.entity.Sales;
import com.inventory.repository.ForecastRepository;
import com.inventory.repository.ProductRepository;
import com.inventory.repository.SalesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.chrono.ChronoLocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@Transactional
public class ForecastService {

    private static final Logger logger = LoggerFactory.getLogger(ForecastService.class);

    @Autowired
    private ForecastRepository forecastRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SalesRepository salesRepository;

    @Autowired
    private AuditLogService auditLogService;

    @Value("${app.forecast.moving-average-days:7}")
    private int movingAverageDays;

    @Value("${app.forecast.min-data-points:3}")
    private int minDataPoints;

    /**
     * Generate forecast for a specific product
     */
    @Async
    public CompletableFuture<Void> generateForecastForProduct(Long productId) {
        logger.info("Generating forecast for product ID: {}", productId);

        try {
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

            // Get recent sales data
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(movingAverageDays * 2);
            List<Sales> recentSales = salesRepository
                    .findRecentSalesByProduct(productId, cutoffDate.toLocalDate());

            if (recentSales.size() < minDataPoints) {
                logger.warn("Insufficient sales data for product {}. Need at least {} data points, found {}",
                        productId, minDataPoints, recentSales.size());
                createDefaultForecast(product, "Insufficient historical data");
                return CompletableFuture.completedFuture(null);
            }

            // Calculate moving average forecast
            double movingAverageForecast = calculateMovingAverage(recentSales);

            // Calculate trend-adjusted forecast
            double trendAdjustedForecast = calculateTrendAdjustedForecast(recentSales);

            // Create forecast records
            createForecast(product, movingAverageForecast, "MOVING_AVERAGE_" + movingAverageDays + "D",
                    "Moving average over " + movingAverageDays + " days");

            createForecast(product, trendAdjustedForecast, "TREND_ADJUSTED",
                    "Trend-adjusted forecast with " + movingAverageDays + " day moving average");

            // Log forecast generation
            auditLogService.logEvent(null,"FORECAST_GENERATED",
                    String.format("Forecast generated for product %s (ID: %d). MA: %.2f, Trend: %.2f",
                            product.getName(), productId, movingAverageForecast, trendAdjustedForecast),
                    "SYSTEM", "/api/forecasts");

            logger.info("Forecast generated successfully for product: {}", productId);

        } catch (Exception e) {
            logger.error("Error generating forecast for product {}: {}", productId, e.getMessage(), e);
        }

        return CompletableFuture.completedFuture(null);
    }

    /**
     * Generate forecasts for all products
     */
    @Async
    public CompletableFuture<Void> generateForecastsForAllProducts() {
        logger.info("Generating forecasts for all products");

        List<Product> products = productRepository.findAll();

        for (Product product : products) {
            generateForecastForProduct(product.getId());
        }

        logger.info("Forecast generation initiated for {} products", products.size());
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Get forecasts within date range
     */
    @Transactional(readOnly = true)
    public List<Forecast> getForecastsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        logger.info("Fetching forecasts between {} and {}", startDate, endDate);
        return forecastRepository.findByForecastDateBetween(startDate.toLocalDate(), endDate.toLocalDate());
    }
    
    /**
     * Get forecasts for a specific product, limited by count
     * @param productId the ID of the product
     * @param limit maximum number of forecasts to return
     * @return list of forecasts for the product, ordered by creation date descending
     */
    @Transactional(readOnly = true)
    public List<Forecast> getForecastsForProduct(Long productId, int limit) {
        logger.info("Fetching up to {} most recent forecasts for product ID: {}", limit, productId);
        // Using the existing repository method with pagination
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return forecastRepository.findByProductId(productId, pageable).getContent();
    }

    /**
     * Get latest forecast for a product
     */
    @Transactional(readOnly = true)
    public Forecast getLatestForecastForProduct(Long productId) {
        logger.info("Fetching latest forecast for product: {}", productId);
        return forecastRepository.findFirstByProductIdOrderByCreatedAtDesc(productId);
    }

    /**
     * Calculate simple moving average
     */
    private double calculateMovingAverage(List<Sales> sales) {
        if (sales.isEmpty()) return 0.0;

        // Group sales by day and sum quantities
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(movingAverageDays);

        double totalSales = sales.stream()
                .filter(sale -> sale.getSaleDate().isAfter(ChronoLocalDate.from(cutoffDate)))
                .mapToInt(Sales::getQuantity)
                .sum();

        return totalSales / movingAverageDays;
    }

    /**
     * Calculate trend-adjusted forecast
     */
    private double calculateTrendAdjustedForecast(List<Sales> sales) {
        if (sales.size() < 4) {
            return calculateMovingAverage(sales);
        }

        // Split data into two periods to calculate trend
        int halfPeriod = movingAverageDays / 2;
        LocalDateTime midPoint = LocalDateTime.now().minusDays(halfPeriod);

        double recentAverage = sales.stream()
                .filter(sale -> sale.getSaleDate().isAfter(ChronoLocalDate.from(midPoint)))
                .mapToInt(Sales::getQuantity)
                .average()
                .orElse(0.0);

        double olderAverage = sales.stream()
                .filter(sale -> sale.getSaleDate().isBefore(ChronoLocalDate.from(midPoint)))
                .mapToInt(Sales::getQuantity)
                .average()
                .orElse(0.0);

        // Calculate trend (positive = increasing, negative = decreasing)
        double trend = (recentAverage - olderAverage) / halfPeriod;

        // Project forward one period
        double baseMovingAverage = calculateMovingAverage(sales);
        return Math.max(0, baseMovingAverage + (trend * halfPeriod));
    }

    /**
     * Create forecast record
     */
    private void createForecast(Product product, double predictedDemand, String algorithm, String notes) {
        Forecast forecast = Forecast.builder()
                .product(product)
                .forecastDate(LocalDate.now())
                .predictedDemand((int) predictedDemand)
                .forecastMethod(Forecast.ForecastMethod.MOVING_AVERAGE)
                .algorithmParameters(algorithm)
                .createdAt(LocalDateTime.now())
                .build();

        // If you need to store notes, you can append them to algorithmParameters
        if (notes != null && !notes.isEmpty()) {
            String params = forecast.getAlgorithmParameters() != null ? 
                forecast.getAlgorithmParameters() + " | Notes: " + notes : 
                "Notes: " + notes;
            forecast.setAlgorithmParameters(params);
        }

        forecastRepository.save(forecast);

        logger.debug("Created forecast for product {}: {} units using {}",
                product.getId(), predictedDemand, algorithm);
    }

    /**
     * Create default forecast when insufficient data
     */
    private void createDefaultForecast(Product product, String reason) {
        // Use reorder threshold as a conservative estimate
        double defaultDemand = product.getReorderThreshold() * 0.1; // 10% of reorder threshold per day

        createForecast(product, defaultDemand, "DEFAULT",
                "Default forecast due to: " + reason);
    }

    /**
     * Get forecast accuracy metrics
     */
    @Transactional(readOnly = true)
    public ForecastAccuracy calculateForecastAccuracy(Long productId, int days) {
        logger.info("Calculating forecast accuracy for product {} over {} days", productId, days);

        LocalDateTime startDate = LocalDateTime.now().minusDays(days);

        // Get forecasts made during this period
        List<Forecast> forecasts = forecastRepository
                .findByProductIdAndCreatedAtAfterOrderByCreatedAtDesc(productId, startDate);

        if (forecasts.isEmpty()) {
            return new ForecastAccuracy(productId, days, 0, 0.0, 0.0, "No forecasts available");
        }

        // Get actual sales during this period
        List<Sales> actualSales = salesRepository
                .findByProductIdAndSaleDateAfterOrderBySaleDateDesc(productId, startDate);

        double totalPredicted = forecasts.stream()
                .mapToDouble(Forecast::getPredictedDemand)
                .sum();

        double totalActual = actualSales.stream()
                .mapToDouble(Sales::getQuantity)
                .sum();
55
        double accuracy = totalActual > 0 ? (1 - Math.abs(totalPredicted - totalActual) / totalActual) * 100 : 0;
        double errorPercentage = totalActual > 0 ? Math.abs(totalPredicted - totalActual) / totalActual * 100 : 0;

        return new ForecastAccuracy(productId, days, forecasts.size(),
                accuracy, errorPercentage, "Accuracy calculation completed");
    }

    public void deleteForecast(Long forecastId) {
        logger.info("Deleting forecast with ID: {}", forecastId);

        Forecast forecast = forecastRepository.findById(forecastId)
                .orElseThrow(() -> new IllegalArgumentException("Forecast not found with ID: " + forecastId));

        // Log the deletion
        auditLogService.logEvent(null,"FORECAST_DELETED",
                "Forecast deleted: " + forecast.getAlgorithmParameters() + " (ID: " + forecastId + ")",
                "SYSTEM", "/api/forecasts/" + forecastId);

        forecastRepository.delete(forecast);

        logger.info("Forecast deleted successfully: {}", forecastId);
    }

    /**
     * Inner class for forecast accuracy metrics
     */
    public static class ForecastAccuracy {
        private Long productId;
        private int periodDays;
        private int forecastCount;
        private double accuracyPercentage;
        private double errorPercentage;
        private String notes;

        public ForecastAccuracy(Long productId, int periodDays, int forecastCount,
                                double accuracyPercentage, double errorPercentage, String notes) {
            this.productId = productId;
            this.periodDays = periodDays;
            this.forecastCount = forecastCount;
            this.accuracyPercentage = accuracyPercentage;
            this.errorPercentage = errorPercentage;
            this.notes = notes;
        }

        // Getters
        public Long getProductId() { return productId; }
        public int getPeriodDays() { return periodDays; }
        public int getForecastCount() { return forecastCount; }
        public double getAccuracyPercentage() { return accuracyPercentage; }
        public double getErrorPercentage() { return errorPercentage; }
        public String getNotes() { return notes; }
    }
}