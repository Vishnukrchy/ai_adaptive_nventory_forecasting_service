package com.inventory.repository;


import com.inventory.model.entity.Product;
import com.inventory.model.entity.Sales;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SalesRepository extends JpaRepository<Sales, Long> {

    List<Sales> findByProduct(Product product);

    List<Sales> findByProductId(Long productId);
    @Query("SELECT s FROM Sales s WHERE s.saleDate BETWEEN :startDate AND :endDate ORDER BY s.saleDate")
    List<Sales> findBySaleDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    List<Sales> findByProductAndSaleDateBetween(Product product, LocalDate startDate, LocalDate endDate);

    List<Sales> findByProductIdAndSaleDateBetween(Long productId, LocalDate startDate, LocalDate endDate);

    @Query("SELECT s FROM Sales s WHERE s.product.id = :productId AND s.saleDate >= :startDate ORDER BY s.saleDate DESC")
    List<Sales> findRecentSalesByProduct(@Param("productId") Long productId, @Param("startDate") LocalDate startDate);

    @Query("SELECT SUM(s.quantity) FROM Sales s WHERE s.product.id = :productId AND s.saleDate BETWEEN :startDate AND :endDate")
    Integer getTotalQuantitySoldByProductInPeriod(@Param("productId") Long productId,
                                                  @Param("startDate") LocalDate startDate,
                                                  @Param("endDate") LocalDate endDate);

    @Query("SELECT AVG(s.quantity) FROM Sales s WHERE s.product.id = :productId AND s.saleDate >= :startDate")
    Double getAverageDailySales(@Param("productId") Long productId, @Param("startDate") LocalDate startDate);

    @Query("SELECT s.saleDate, SUM(s.quantity) FROM Sales s WHERE s.product.id = :productId " +
            "AND s.saleDate BETWEEN :startDate AND :endDate GROUP BY s.saleDate ORDER BY s.saleDate")
    List<Object[]> getDailySalesByProduct(@Param("productId") Long productId,
                                          @Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);

    @Query("SELECT p.category, SUM(s.quantity) FROM Sales s JOIN s.product p " +
            "WHERE s.saleDate BETWEEN :startDate AND :endDate GROUP BY p.category")
    List<Object[]> getSalesByCategory(@Param("startDate") LocalDate startDate,
                                      @Param("endDate") LocalDate endDate);

    @Query("SELECT SUM(s.totalAmount) FROM Sales s WHERE s.saleDate BETWEEN :startDate AND :endDate")
    Double getTotalRevenueInPeriod(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT p.name, SUM(s.quantity) as totalSold FROM Sales s JOIN s.product p " +
            "WHERE s.saleDate BETWEEN :startDate AND :endDate GROUP BY p.id, p.name " +
            "ORDER BY totalSold DESC")
    List<Object[]> getTopSellingProducts(@Param("startDate") LocalDate startDate,
                                         @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(s) FROM Sales s WHERE s.saleDate = :date")
    long countSalesOnDate(@Param("date") LocalDate date);

    List<Sales> findByLocation(String location);

    List<Sales> findByCustomerNameContainingIgnoreCase(String customerName);

    @Query("SELECT s FROM Sales s WHERE s.correlationId = :correlationId")
    List<Sales> findByCorrelationId(@Param("correlationId") String correlationId);
    @Query("SELECT s FROM Sales s WHERE s.product.id = :productId AND s.saleDate >= :startDate ORDER BY s.saleDate DESC")
    List<Sales> findByProductIdAndSaleDateAfterOrderBySaleDateDesc(Long productId, LocalDateTime startDate);
    @Query("SELECT s FROM Sales s WHERE s.product.id = :productId ORDER BY s.createdAt DESC")
    List<Sales> findByProductIdOrderByCreatedAtDesc(Long productId);
}