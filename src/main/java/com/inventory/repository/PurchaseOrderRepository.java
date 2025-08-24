package com.inventory.repository;


import com.inventory.model.entity.Product;
import com.inventory.model.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    List<PurchaseOrder> findByProduct(Product product);

    List<PurchaseOrder> findByProductId(Long productId);

    List<PurchaseOrder> findByStatus(PurchaseOrder.OrderStatus status);

    List<PurchaseOrder> findByOrderDateBetween(LocalDate startDate, LocalDate endDate);

    List<PurchaseOrder> findByExpectedArrivalDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.status = 'PENDING' ORDER BY po.expectedArrivalDate")
    List<PurchaseOrder> findPendingOrders();

    @Query("SELECT po FROM PurchaseOrder po WHERE po.status IN ('PENDING', 'ORDERED', 'SHIPPED') " +
            "AND po.expectedArrivalDate < :currentDate")
    List<PurchaseOrder> findOverdueOrders(@Param("currentDate") LocalDate currentDate);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.status = 'PARTIALLY_RECEIVED'")
    List<PurchaseOrder> findPartiallyReceivedOrders();

    @Query("SELECT po FROM PurchaseOrder po WHERE po.product.id = :productId AND po.status IN ('PENDING', 'ORDERED', 'SHIPPED')")
    List<PurchaseOrder> findActivePurchaseOrdersByProduct(@Param("productId") Long productId);

    @Query("SELECT SUM(po.quantityOrdered - po.quantityReceived) FROM PurchaseOrder po " +
            "WHERE po.product.id = :productId AND po.status IN ('PENDING', 'ORDERED', 'SHIPPED', 'PARTIALLY_RECEIVED')")
    Integer getTotalPendingQuantityByProduct(@Param("productId") Long productId);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.supplierName = :supplierName ORDER BY po.orderDate DESC")
    List<PurchaseOrder> findBySupplier(@Param("supplierName") String supplierName);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.createdBy = :userId ORDER BY po.createdAt DESC")
    List<PurchaseOrder> findByCreatedBy(@Param("userId") Long userId);

    @Query("SELECT COUNT(po) FROM PurchaseOrder po WHERE po.status = :status")
    long countByStatus(@Param("status") PurchaseOrder.OrderStatus status);

    @Query("SELECT SUM(po.totalCost) FROM PurchaseOrder po WHERE po.orderDate BETWEEN :startDate AND :endDate")
    Double getTotalCostInPeriod(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT po.supplierName, COUNT(po) FROM PurchaseOrder po GROUP BY po.supplierName ORDER BY COUNT(po) DESC")
    List<Object[]> getOrderCountBySupplier();

    @Query("SELECT po FROM PurchaseOrder po WHERE po.correlationId = :correlationId")
    List<PurchaseOrder> findByCorrelationId(@Param("correlationId") String correlationId);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.expectedArrivalDate = :date AND po.status IN ('ORDERED', 'SHIPPED')")
    List<PurchaseOrder> findOrdersExpectedToday(@Param("date") LocalDate date);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.orderReference = :reference")
    List<PurchaseOrder> findByOrderReference(@Param("reference") String reference);

    @Query("SELECT po FROM PurchaseOrder po WHERE po.product.id = :productId ORDER BY po.orderDate DESC")
    List<PurchaseOrder> findOrderHistoryByProduct(@Param("productId") Long productId);
}
