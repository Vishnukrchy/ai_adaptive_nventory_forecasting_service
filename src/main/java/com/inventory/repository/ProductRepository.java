package com.inventory.repository;


import com.inventory.model.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCategory(String category);

    List<Product> findByActiveTrue();

    List<Product> findByActiveTrueOrderByNameAsc();

    @Query("SELECT p FROM Product p WHERE p.currentStock <= p.reorderThreshold AND p.active = true")
    List<Product> findProductsNeedingRestock();

    @Query("SELECT p FROM Product p WHERE p.currentStock = 0 AND p.active = true")
    List<Product> findOutOfStockProducts();

    @Query("SELECT p FROM Product p WHERE p.currentStock > 0 AND p.currentStock <= p.reorderThreshold AND p.active = true")
    List<Product> findLowStockProducts();

    List<Product> findByNameContainingIgnoreCase(String name);

    List<Product> findByCategoryAndActiveTrue(String category);

    @Query("SELECT DISTINCT p.category FROM Product p WHERE p.active = true ORDER BY p.category")
    List<String> findAllActiveCategories();

    @Query("SELECT p FROM Product p WHERE p.supplierName = :supplierName AND p.active = true")
    List<Product> findBySupplier(@Param("supplierName") String supplierName);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.category = :category AND p.active = true")
    long countByCategory(@Param("category") String category);

    @Query("SELECT p FROM Product p WHERE p.active = true AND " +
            "(LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.category) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.supplierName) LIKE LOWER(CONCAT('%', :search, '%')))")
    List<Product> searchProducts(@Param("search") String search);

    @Query("SELECT p FROM Product p LEFT JOIN FETCH p.forecasts f " +
            "WHERE p.id = :productId AND p.active = true")
    Optional<Product> findByIdWithForecasts(@Param("productId") Long productId);

    @Query("SELECT SUM(p.currentStock * p.unitPrice) FROM Product p WHERE p.active = true AND p.unitPrice IS NOT NULL")
    Double getTotalInventoryValue();
    @Query("SELECT p FROM Product p WHERE p.name = :name AND p.category = :category AND p.active = true")
    Optional<Product> findByNameAndCategory(String name, String category);

    @Query("SELECT p FROM Product p WHERE p.id = :productId AND p.active = true")
    boolean hasActiveSalesOrOrders(Long productId);
}