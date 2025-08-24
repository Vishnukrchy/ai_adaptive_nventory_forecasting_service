package com.inventory.repository;

import com.inventory.model.entity.PurchaseOrder;
import com.inventory.model.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    // Find active suppliers
    List<Supplier> findByIsActiveTrue();

    // Find by name
    Optional<Supplier> findByNameIgnoreCase(String name);

    // Search suppliers by name or contact person
    @Query("SELECT s FROM Supplier s WHERE " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(s.contactPerson) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) " +
            "AND s.isActive = :isActive")
    Page<Supplier> searchSuppliers(@Param("searchTerm") String searchTerm,
                                   @Param("isActive") Boolean isActive,
                                   Pageable pageable);

    // Find suppliers by reliability score range
    List<Supplier> findByReliabilityScoreBetweenAndIsActiveTrue(BigDecimal minScore, BigDecimal maxScore);

    // Find suppliers with lead time less than specified days
    List<Supplier> findByLeadTimeDaysLessThanEqualAndIsActiveTrue(Integer maxLeadTime);

    // Find top suppliers by reliability
    @Query("SELECT s FROM Supplier s WHERE s.isActive = true ORDER BY s.reliabilityScore DESC")
    List<Supplier> findTopSuppliersByReliability(Pageable pageable);

    // Count active suppliers
    long countByIsActiveTrue();

    // Find suppliers with minimum order amount less than specified
    List<Supplier> findByMinimumOrderAmountLessThanEqualAndIsActiveTrue(BigDecimal maxAmount);

    // Custom query to find best supplier for a product based on reliability and lead time
    @Query("SELECT s FROM Supplier s JOIN s.products p WHERE p.id = :productId " +
            "AND s.isActive = true ORDER BY s.reliabilityScore DESC, s.leadTimeDays ASC")
    List<Supplier> findBestSuppliersForProduct(@Param("productId") Long productId);
}
