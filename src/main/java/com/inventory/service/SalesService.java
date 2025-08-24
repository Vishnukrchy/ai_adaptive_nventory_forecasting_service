package com.inventory.service;

import com.inventory.model.dto.SalesRequest;
import com.inventory.model.dto.SalesResponse;
import com.inventory.model.entity.Product;
import com.inventory.model.entity.Sales;
import com.inventory.repository.ProductRepository;
import com.inventory.repository.SalesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class SalesService {

    private static final Logger logger = LoggerFactory.getLogger(SalesService.class);

    @Autowired
    private SalesRepository salesRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductService productService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private ForecastService forecastService;

    /**
     * Record a new sale
     */
    public SalesResponse recordSale(SalesRequest request, String recordedBy) {
        logger.info("Recording sale for product ID: {}, quantity: {}", request.getProductId(), request.getQuantitySold());

        try {
            // Validate product exists
            Product product = productRepository.findById(request.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + request.getProductId()));

            // Check if enough stock is available
            if (product.getCurrentStock() < request.getQuantitySold()) {
                throw new IllegalStateException(
                        String.format("Insufficient stock. Available: %d, Requested: %d",
                                product.getCurrentStock(), request.getQuantitySold()));
            }

            // Create sales record
            Sales sale = new Sales();
            sale.setProduct(product);
            sale.setQuantity(request.getQuantitySold());
            sale.setTotalAmount(request.getSalePrice() != null ? request.getSalePrice() : product.getUnitPrice());
            sale.setSaleDate(LocalDate.from(request.getSaleDate() != null ? request.getSaleDate() : LocalDateTime.now()));
            sale.setCustomerName(request.getCustomerName());
            sale.setLocation(request.getLocation());
            sale.setNotes(request.getNotes());
            sale.setCreatedAt(LocalDateTime.now());

            // Calculate total amount
            if (sale.getTotalAmount()!= null) {
                sale.setTotalAmount(sale.getTotalAmount().multiply(BigDecimal.valueOf(request.getQuantitySold())));
            }

            Sales savedSale = salesRepository.save(sale);

            // Update product stock
            Integer newStock = product.getCurrentStock() - request.getQuantitySold();
            productService.updateProductStock(product.getId(), newStock,
                    "Sale recorded (Sale ID: " + savedSale.getId() + ")", recordedBy);

            // Log the sale
            auditLogService.logEvent(null,"SALE_RECORDED",
                    String.format("Sale recorded: %d units of %s (Product ID: %d, Sale ID: %d)",
                            request.getQuantitySold(), product.getName(), product.getId(), savedSale.getId()),
                    recordedBy, "/api/sales");

            // Trigger forecast recalculation
            forecastService.generateForecastForProduct(product.getId());

            logger.info("Sale recorded successfully with ID: {}", savedSale.getId());
            return new SalesResponse(savedSale);

        } catch (Exception e) {
            logger.error("Error recording sale: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Get sales by product ID
     */
    @Transactional(readOnly = true)
    public List<SalesResponse> getSalesByProduct(Long productId) {
        logger.info("Fetching sales for product ID: {}", productId);

        List<Sales> sales = salesRepository.findByProductIdOrderByCreatedAtDesc(productId);
        return sales.stream()
                .map(SalesResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * Get sales within date range
     */
    @Transactional(readOnly = true)
    public List<SalesResponse> getSalesByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        logger.info("Fetching sales between {} and {}", startDate, endDate);

        List<Sales> sales = salesRepository.findBySaleDateBetween(startDate, endDate);
        return sales.stream()
                .map(SalesResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * Get all sales with pagination
     */
    @Transactional(readOnly = true)
    public Page<SalesResponse> getAllSales(Pageable pageable) {
        logger.info("Fetching all sales with pagination");

        Page<Sales> sales = salesRepository.findAll(pageable);
        return sales.map(SalesResponse::new);
    }

    /**
     * Get sales summary for a product
     */
    @Transactional(readOnly = true)
    public SalesSummary getSalesSummaryForProduct(Long productId, int days) {
        logger.info("Generating sales summary for product {} over {} days", productId, days);

        LocalDateTime startDate = LocalDateTime.now().minusDays(days);
        List<Sales> sales = salesRepository.findByProductIdAndSaleDateAfterOrderBySaleDateDesc(productId, startDate);

        int totalQuantity = sales.stream().mapToInt(Sales::getQuantity).sum();
        BigDecimal totalRevenue = sales.stream()
                .map(s -> s.getTotalAmount() != null ? s.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double averageDailySales = (double) totalQuantity / days;

        return new SalesSummary(productId, days, sales.size(), totalQuantity, totalRevenue, averageDailySales);
    }

    /**
     * Delete sale (soft delete) - rare operation, usually for corrections
     */
    public void deleteSale(Long saleId, String deletedBy) {
        logger.info("Deleting sale with ID: {}", saleId);

        Sales sale = salesRepository.findById(saleId)
                .orElseThrow(() -> new IllegalArgumentException("Sale not found with ID: " + saleId));

        // Restore product stock
        Product product = sale.getProduct();
        Integer newStock = product.getCurrentStock() + sale.getQuantity();
        productService.updateProductStock(product.getId(), newStock,
                "Sale deletion (Sale ID: " + saleId + ")", deletedBy);

        salesRepository.delete(sale);

        // Log the deletion
        auditLogService.logEvent(null,"SALE_DELETED",
                String.format("Sale deleted: %d units of %s (Sale ID: %d)",
                        sale.getQuantity(), product.getName(), saleId),
                deletedBy, "/api/sales/" + saleId);

        // Trigger forecast recalculation
        forecastService.generateForecastForProduct(product.getId());

        logger.info("Sale deleted successfully: {}", saleId);
    }

    // Inner class for sales summary
    public static class SalesSummary {
        private Long productId;
        private int periodDays;
        private int totalTransactions;
        private int totalQuantitySold;
        private BigDecimal totalRevenue;
        private double averageDailySales;

        public SalesSummary(Long productId, int periodDays, int totalTransactions,
                            int totalQuantitySold, BigDecimal totalRevenue, double averageDailySales) {
            this.productId = productId;
            this.periodDays = periodDays;
            this.totalTransactions = totalTransactions;
            this.totalQuantitySold = totalQuantitySold;
            this.totalRevenue = totalRevenue;
            this.averageDailySales = averageDailySales;
        }

        // Getters
        public Long getProductId() { return productId; }
        public int getPeriodDays() { return periodDays; }
        public int getTotalTransactions() { return totalTransactions; }
        public int getTotalQuantitySold() { return totalQuantitySold; }
        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public double getAverageDailySales() { return averageDailySales; }
    }
}

