package com.inventory.service;

import com.inventory.model.dto.ProductRequest;
import com.inventory.model.dto.ProductResponse;
import com.inventory.model.entity.Product;
import com.inventory.model.entity.Forecast;
import com.inventory.repository.ProductRepository;
import com.inventory.repository.ForecastRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductService.class);

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ForecastRepository forecastRepository;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private ForecastService forecastService;

    /**
     * Create a new product
     */
    public ProductResponse createProduct(ProductRequest request, String createdBy) {
        logger.info("Creating new product: {}", request.getName());

        try {
            // Check if product with same name already exists in same category
            Optional<Product> existingProduct = productRepository
                    .findByNameAndCategory(request.getName(), request.getCategory());

            if (existingProduct.isPresent()) {
                throw new IllegalArgumentException(
                        "Product with name '" + request.getName() +
                                "' already exists in category '" + request.getCategory() + "'");
            }

            // Create new product
            Product product = new Product();
            product.setName(request.getName());
            product.setCategory(request.getCategory());
            product.setCurrentStock(request.getCurrentStock());
            product.setReorderThreshold(request.getReorderThreshold());
            product.setLeadTimeDays(request.getLeadTimeDays());
            product.setDescription(request.getDescription());
            product.setUnitPrice(request.getUnitPrice());
            product.setCreatedAt(LocalDateTime.now());
            product.setUpdatedAt(LocalDateTime.now());

            Product savedProduct = productRepository.save(product);

            // Log the creation
            auditLogService.logEvent(null,"PRODUCT_CREATED",
                    "Product created: " + savedProduct.getName() + " (ID: " + savedProduct.getId() + ")",
                    createdBy, "/api/products");

            // Generate initial forecast
            forecastService.generateForecastForProduct(savedProduct.getId());

            logger.info("Product created successfully with ID: {}", savedProduct.getId());
            return buildProductResponse(savedProduct);

        } catch (Exception e) {
            logger.error("Error creating product: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Get product by ID with latest forecast data
     */
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long productId) {
        logger.info("Fetching product with ID: {}", productId);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

        return buildProductResponse(product);
    }

    /**
     * Get all products with pagination
     */
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        logger.info("Fetching all products with pagination");

        Page<Product> products = productRepository.findAll(pageable);
        return products.map(this::buildProductResponse);
    }

    /**
     * Get products by category
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(String category) {
        logger.info("Fetching products for category: {}", category);

        List<Product> products = productRepository.findByCategory(category);
        return products.stream()
                .map(this::buildProductResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get products that need reordering
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsNeedingReorder() {
        logger.info("Fetching products that need reordering");

        List<Product> products = productRepository.findProductsNeedingRestock();
        return products.stream()
                .map(this::buildProductResponse)
                .collect(Collectors.toList());
    }

    /**
     * Update product details
     */
    public ProductResponse updateProduct(Long productId, ProductRequest request, String updatedBy) {
        logger.info("Updating product with ID: {}", productId);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

        // Update fields
        product.setName(request.getName());
        product.setCategory(request.getCategory());
        product.setCurrentStock(request.getCurrentStock());
        product.setReorderThreshold(request.getReorderThreshold());
        product.setLeadTimeDays(request.getLeadTimeDays());
        product.setDescription(request.getDescription());
        product.setUnitPrice(request.getUnitPrice());
        product.setUpdatedAt(LocalDateTime.now());

        Product savedProduct = productRepository.save(product);

        // Log the update
        auditLogService.logEvent(null,"PRODUCT_UPDATED",
                "Product updated: " + savedProduct.getName() + " (ID: " + savedProduct.getId() + ")",
                updatedBy, "/api/products/" + productId);

        logger.info("Product updated successfully: {}", productId);
        return buildProductResponse(savedProduct);
    }

    /**
     * Update product stock (used by sales and purchase orders)
     */
    public void updateProductStock(Long productId, Integer newStock, String reason, String updatedBy) {
        logger.info("Updating stock for product {}: new stock = {}, reason = {}", productId, newStock, reason);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

        Integer oldStock = product.getCurrentStock();
        product.setCurrentStock(newStock);
        product.setUpdatedAt(LocalDateTime.now());

        productRepository.save(product);

        // Log stock change
        auditLogService.logEvent(null,"STOCK_UPDATED",
                String.format("Stock updated for product %s (ID: %d) from %d to %d. Reason: %s",
                        product.getName(), productId, oldStock, newStock, reason),
                updatedBy, "/api/products/" + productId + "/stock");

        // Trigger forecast recalculation if stock changed significantly
        if (Math.abs(oldStock - newStock) > 5) {
            forecastService.generateForecastForProduct(productId);
        }
    }

    /**
     * Delete product (soft delete)
     */
    public void deleteProduct(Long productId, String deletedBy) {
        logger.info("Deleting product with ID: {}", productId);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

        // Check if product has active sales or orders
        if (productRepository.hasActiveSalesOrOrders(productId)) {
            throw new IllegalStateException("Cannot delete product with existing sales or orders");
        }

        productRepository.delete(product);

        // Log the deletion
        auditLogService.logEvent(null,"PRODUCT_DELETED",
                "Product deleted: " + product.getName() + " (ID: " + productId + ")",
                deletedBy, "/api/products/" + productId);

        logger.info("Product deleted successfully: {}", productId);
    }

    /**
     * Build ProductResponse with forecast data
     */
    private ProductResponse buildProductResponse(Product product) {
        ProductResponse response = new ProductResponse(product);

        // Get latest forecasts for this product
        List<Forecast> latestForecasts = forecastRepository.findTop5ByProductIdOrderByCreatedAtDesc(product.getId());
        List<ProductResponse.ForecastData> forecastData = latestForecasts.stream()
                .map(ProductResponse.ForecastData::new)
                .collect(Collectors.toList());

        response.setLatestForecasts(forecastData);
        return response;
    }
}
