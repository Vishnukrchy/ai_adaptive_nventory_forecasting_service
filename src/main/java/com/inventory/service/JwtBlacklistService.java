package com.inventory.service;
import com.inventory.model.entity.JwtBlacklist;
import com.inventory.repository.JwtBlacklistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional
public class JwtBlacklistService {

    private static final Logger logger = LoggerFactory.getLogger(JwtBlacklistService.class);

    @Autowired
    private JwtBlacklistRepository jwtBlacklistRepository;

    /**
     * Add token to blacklist
     */
    public void blacklistToken(String token, String reason, LocalDateTime expiryDate) {
        try {
            JwtBlacklist blacklistedToken = new JwtBlacklist();
            blacklistedToken.setTokenHash(token);
            blacklistedToken.setReason(reason);
            blacklistedToken.setBlacklistedAt(LocalDateTime.now());
            blacklistedToken.setExpiryDate(expiryDate);

            jwtBlacklistRepository.save(blacklistedToken);
            logger.info("Token blacklisted successfully. Reason: {}", reason);
        } catch (Exception e) {
            logger.error("Error blacklisting token: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to blacklist token", e);
        }
    }

    /**
     * Check if token is blacklisted
     */
    @Transactional(readOnly = true)
    public boolean isTokenBlacklisted(String token) {
        try {
            Optional<JwtBlacklist> blacklistedToken = jwtBlacklistRepository.findByTokenHash(token);
            boolean isBlacklisted = blacklistedToken.isPresent();

            if (isBlacklisted) {
                logger.debug("Token found in blacklist");
            }

            return isBlacklisted;
        } catch (Exception e) {
            logger.error("Error checking token blacklist status: {}", e.getMessage(), e);
            // In case of error, assume token is not blacklisted to avoid blocking valid users
            return false;
        }
    }

    /**
     * Clean expired tokens from blacklist (runs every hour)
     */
    @Scheduled(fixedRate = 3600000) // 1 hour
    @Transactional
    public void cleanExpiredTokens() {
        try {
            LocalDateTime now = LocalDateTime.now();
            int deletedCount = jwtBlacklistRepository.deleteByExpiryDateBefore(now);

            if (deletedCount > 0) {
                logger.info("Cleaned {} expired tokens from blacklist", deletedCount);
            }
        } catch (Exception e) {
            logger.error("Error cleaning expired tokens: {}", e.getMessage(), e);
        }
    }
}