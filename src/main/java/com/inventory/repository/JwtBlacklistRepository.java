package com.inventory.repository;


import com.inventory.model.entity.JwtBlacklist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface JwtBlacklistRepository extends JpaRepository<JwtBlacklist, Long> {

    Optional<JwtBlacklist> findByTokenHash(String tokenHash);

    boolean existsByTokenHash(String tokenHash);

    List<JwtBlacklist> findByUserId(Long userId);

    List<JwtBlacklist> findByExpiryDateBefore(LocalDateTime expiryDate);

    @Query("SELECT jb FROM JwtBlacklist jb WHERE jb.expiryDate > :currentTime")
    List<JwtBlacklist> findActiveBlacklistedTokens(@Param("currentTime") LocalDateTime currentTime);

    @Query("SELECT COUNT(jb) FROM JwtBlacklist jb WHERE jb.userId = :userId AND jb.expiryDate > :currentTime")
    long countActiveTokensByUser(@Param("userId") Long userId, @Param("currentTime") LocalDateTime currentTime);

    // Cleanup expired tokens
    @Modifying
    @Transactional
    @Query("DELETE FROM JwtBlacklist jb WHERE jb.expiryDate < :currentTime")
    int deleteExpiredTokens(@Param("currentTime") LocalDateTime currentTime);

    @Query("SELECT COUNT(jb) FROM JwtBlacklist jb WHERE jb.expiryDate < :currentTime")
    long countExpiredTokens(@Param("currentTime") LocalDateTime currentTime);

    // Security analysis
    @Query("SELECT jb.ipAddress, COUNT(jb) FROM JwtBlacklist jb WHERE jb.blacklistedAt BETWEEN :startTime AND :endTime " +
            "GROUP BY jb.ipAddress ORDER BY COUNT(jb) DESC")
    List<Object[]> getBlacklistStatsByIp(@Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime);

    @Query("SELECT jb FROM JwtBlacklist jb WHERE jb.userId = :userId ORDER BY jb.blacklistedAt DESC")
    List<JwtBlacklist> findUserTokenHistory(@Param("userId") Long userId);
    @Modifying
    int deleteByExpiryDateBefore(LocalDateTime now);
}