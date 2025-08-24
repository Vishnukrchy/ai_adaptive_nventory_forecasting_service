package com.inventory.repository;

import com.inventory.model.entity.Product;
import com.inventory.model.entity.PurchaseOrder;
import com.inventory.model.entity.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, Long> {

    // Find items by purchase order
    List<PurchaseOrderItem> findByPurchaseOrder(PurchaseOrder purchaseOrder);

    // Find items by product
    List<PurchaseOrderItem> findByProduct(Product product);

    // Find items by purchase order and product
    List<PurchaseOrderItem> findByPurchaseOrderAndProduct(PurchaseOrder purchaseOrder, Product product);

    // Find items that are not fully received
    @Query("SELECT poi FROM PurchaseOrderItem poi WHERE poi.quantityReceived < poi.quantityOrdered")
    List<PurchaseOrderItem> findIncompleteItems();

    // Find items by purchase order status
    @Query("SELECT poi FROM PurchaseOrderItem poi WHERE poi.purchaseOrder.status = :status")
    List<PurchaseOrderItem> findByOrderStatus(@Param("status") PurchaseOrder.OrderStatus status);

    // Calculate total quantity ordered for a product in a date range
    @Query("SELECT COALESCE(SUM(poi.quantityOrdered), 0) FROM PurchaseOrderItem poi " +
            "WHERE poi.product.id = :productId " +
            "AND poi.purchaseOrder.orderedDate BETWEEN :startDate AND :endDate")
    Integer calculateTotalQuantityOrderedByProduct(@Param("productId") Long productId,
                                                   @Param("startDate") LocalDateTime startDate,
                                                   @Param("endDate") LocalDateTime endDate);

    // Calculate total quantity received for a product in a date range
    @Query("SELECT COALESCE(SUM(poi.quantityReceived), 0) FROM PurchaseOrderItem poi " +
            "WHERE poi.product.id = :productId " +
            "AND poi.purchaseOrder.receivedDate BETWEEN :startDate AND :endDate")
    Integer calculateTotalQuantityReceivedByProduct(@Param("productId") Long productId,
                                                    @Param("startDate") LocalDateTime startDate,
                                                    @Param("endDate") LocalDateTime endDate);

    // Find items with high value (line total greater than specified amount)
    List<PurchaseOrderItem> findByLineTotalGreaterThan(BigDecimal amount);

    // Find pending items for a specific product
    @Query("SELECT poi FROM PurchaseOrderItem poi WHERE poi.product.id = :productId " +
            "AND poi.purchaseOrder.status NOT IN ('RECEIVED', 'CANCELLED') " +
            "AND poi.quantityReceived < poi.quantityOrdered")
    List<PurchaseOrderItem> findPendingItemsByProduct(@Param("productId") Long productId);

    // Calculate pending quantity for a product (ordered but not received)
    @Query("SELECT COALESCE(SUM(poi.quantityOrdered - poi.quantityReceived), 0) " +
            "FROM PurchaseOrderItem poi WHERE poi.product.id = :productId " +
            "AND poi.purchaseOrder.status NOT IN ('RECEIVED', 'CANCELLED')")
    Integer calculatePendingQuantityByProduct(@Param("productId") Long productId);

    // Find top selling products by order quantity
    @Query("SELECT poi.product, SUM(poi.quantityOrdered) as totalOrdered " +
            "FROM PurchaseOrderItem poi " +
            "WHERE poi.purchaseOrder.orderedDate BETWEEN :startDate AND :endDate " +
            "GROUP BY poi.product ORDER BY totalOrdered DESC")
    List<Object[]> findTopOrderedProducts(@Param("startDate") LocalDateTime startDate,
                                          @Param("endDate") LocalDateTime endDate);
}