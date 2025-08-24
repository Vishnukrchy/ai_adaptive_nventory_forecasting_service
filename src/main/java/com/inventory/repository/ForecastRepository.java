package com.inventory.repository;


import com.inventory.model.entity.Forecast;
import com.inventory.model.entity.Product;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public interface ForecastRepository extends JpaRepository<Forecast, Long> {

    List<Forecast> findByProduct(Product product);

    List<Forecast> findByProductId(Long productId);

    List<Forecast> findByForecastDateBetween(LocalDate startDate, LocalDate endDate);

    List<Forecast> findByProductAndForecastDateBetween(Product product, LocalDate startDate, LocalDate endDate);

    List<Forecast> findByProductIdAndForecastDateBetween(Long productId, LocalDate startDate, LocalDate endDate);

    @Query("SELECT f FROM Forecast f WHERE f.product.id = :productId ORDER BY f.forecastDate DESC")
    List<Forecast> findLatestForecastsByProduct(@Param("productId") Long productId);

    @Query("SELECT f FROM Forecast f WHERE f.product.id = :productId AND f.forecastDate = :date")
    Optional<Forecast> findByProductAndDate(@Param("productId") Long productId, @Param("date") LocalDate date);

    @Query("SELECT f FROM Forecast f WHERE f.product.id = :productId ORDER BY f.forecastDate DESC LIMIT 1")
    Optional<Forecast> findLatestForecastByProduct(@Param("productId") Long productId);

    @Query("SELECT f FROM Forecast f WHERE f.forecastDate = :date ORDER BY f.product.name")
    List<Forecast> findAllForecastsForDate(@Param("date") LocalDate date);

    @Query("SELECT f FROM Forecast f WHERE f.confidenceLevel >= :minConfidence ORDER BY f.confidenceLevel DESC")
    List<Forecast> findHighConfidenceForecasts(@Param("minConfidence") java.math.BigDecimal minConfidence);

    @Query("SELECT f FROM Forecast f WHERE f.actualDemand IS NOT NULL AND f.accuracyScore IS NOT NULL " +
            "ORDER BY f.accuracyScore DESC")
    List<Forecast> findForecastsWithAccuracy();

    @Query("SELECT AVG(f.accuracyScore) FROM Forecast f WHERE f.actualDemand IS NOT NULL " +
            "AND f.product.id = :productId")
    Double getAverageAccuracyByProduct(@Param("productId") Long productId);

    @Query("SELECT f.forecastMethod, AVG(f.accuracyScore) FROM Forecast f " +
            "WHERE f.actualDemand IS NOT NULL GROUP BY f.forecastMethod")
    List<Object[]> getAccuracyByMethod();

    @Query("SELECT f FROM Forecast f WHERE f.forecastDate BETWEEN :startDate AND :endDate " +
            "AND f.actualDemand IS NULL ORDER BY f.forecastDate")
    List<Forecast> findForecastsWithoutActuals(@Param("startDate") LocalDate startDate,
                                               @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(f) FROM Forecast f WHERE f.forecastDate = :date")
    long countForecastsForDate(@Param("date") LocalDate date);

    @Query("SELECT f FROM Forecast f WHERE f.correlationId = :correlationId")
    List<Forecast> findByCorrelationId(@Param("correlationId") String correlationId);

    @Query("SELECT p.category, AVG(f.predictedDemand) FROM Forecast f JOIN f.product p " +
            "WHERE f.forecastDate BETWEEN :startDate AND :endDate GROUP BY p.category")
    List<Object[]> getAverageDemandByCategory(@Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate);

    @Query("SELECT f FROM Forecast f WHERE f.product.id IN :productIds AND f.forecastDate >= :fromDate " +
            "ORDER BY f.product.id, f.forecastDate")
    List<Forecast> findForecastsForProducts(@Param("productIds") List<Long> productIds,
                                            @Param("fromDate") LocalDate fromDate);

    Forecast findFirstByProductIdOrderByCreatedAtDesc(Long productId);
    @Query("SELECT f FROM Forecast f WHERE f.product.id = :productId AND f.createdAt >= :startDate ORDER BY f.createdAt DESC")
    List<Forecast> findByProductIdAndCreatedAtAfterOrderByCreatedAtDesc(Long productId, LocalDateTime startDate);
     @Query("SELECT f FROM Forecast f WHERE f.product.id = :id ORDER BY f.createdAt DESC LIMIT 5")
    List<Forecast> findTop5ByProductIdOrderByCreatedAtDesc(Long id);

    Slice<Forecast> findByProductId(Long productId, Pageable pageable);


    Map<Object, Object> findByForecastDateBetween(LocalDateTime yesterday, LocalDateTime now);
}