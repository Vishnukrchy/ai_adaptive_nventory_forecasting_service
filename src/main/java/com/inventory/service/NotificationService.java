package com.inventory.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * NotificationService handles sending notifications to users.
 * This is a basic example for beginners.
 */
@Service
public class 4NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    /**
     * Send a notification to a user.
     * For now, this just logs the notification message.
     *
     * @param recipient The recipient's identifier (e.g., email or username)
     * @param message   The notification message
     */
    public void sendNotification(String recipient, String message) {
        // Log the notification (in a real app, send email/SMS/etc.)
        logger.info("Sending notification to {}: {}", recipient, message);
    }
}

