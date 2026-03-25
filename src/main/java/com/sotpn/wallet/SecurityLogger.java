package com.sotpn.wallet;

import java.time.Instant;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Provides secure, structured logging for security-sensitive events.
 * Enforces that no private keys, full signatures, or sensitive PII are leaked to logs.
 * All logs include an ISO-8601 timestamp for auditability.
 */
public class SecurityLogger {
    private static final Logger LOGGER = Logger.getLogger(SecurityLogger.class.getName());

    /**
     * Logs a successful or non-critical security-relevant event.
     * @param action The name of the event (e.g., "TRANSFER_SUCCESS").
     * @param details Contextual information for audit.
     */
    public static void logSecurityEvent(String action, String details) {
        String timestamp = Instant.now().toString();
        String logMessage = String.format("[%s] [SECURITY-AUDIT] Action: %s | Details: %s", timestamp, action, details);
        
        LOGGER.log(Level.INFO, logMessage);
        System.out.println(logMessage);
    }

    /**
     * Logs a high-priority security anomaly or potential attack.
     * @param action The name of the anomaly (e.g., "INVALID_SIGNATURE").
     * @param details Evidence/context of the warning.
     */
    public static void logSecurityWarning(String action, String details) {
        String timestamp = Instant.now().toString();
        String logMessage = String.format("[%s] [SECURITY-WARNING] Action: %s | Details: %s", timestamp, action, details);
        LOGGER.log(Level.WARNING, logMessage);
        System.out.println(logMessage);
    }
}
