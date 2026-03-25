package com.sotpn.wallet;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Service responsible for recovering the system from inconsistent states,
 * such as orphaned locked tokens after a system crash.
 */
public class RecoveryService {
    private final TokenRepository tokenRepo;
    private long lockTimeout = 5000; // Default 5s

    /**
     * Constructs a RecoveryService.
     * @param tokenRepo The repository to scan for orphaned tokens.
     */
    public RecoveryService(TokenRepository tokenRepo) {
        this.tokenRepo = tokenRepo;
    }

    /**
     * Sets the threshold for considering a token "orphaned".
     * @param lockTimeout Time in milliseconds.
     */
    public void setLockTimeout(long lockTimeout) {
        this.lockTimeout = lockTimeout;
    }

    /**
     * Scans the TokenRepository and unlocks any tokens that have been LOCKED 
     * for longer than the lockTimeout, assuming the transaction that locked them 
     * has crashed or failed.
     */
    public void recover() {
        System.out.println("[RECOVERY] Scanning for orphaned locked tokens...");
        // In a real app, this would check if these tokens are part of a pending transaction in TransactionRepository.
        // For this simulation, we unlock any LOCKED tokens.
        try {
            Field storeField = TokenRepository.class.getDeclaredField("tokenStore");
            storeField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, Token> tokenStore = (Map<String, Token>) storeField.get(tokenRepo);
            
            long now = System.currentTimeMillis();
            
            synchronized(tokenRepo) {
                for (Token token : tokenStore.values()) {
                    if (token.isLocked() && (now - token.getLastLockTime() >= lockTimeout)) {
                        System.out.println("[RECOVERY] Unlocking orphaned token: " + token.getId() + " (Locked for >= " + lockTimeout + "ms)");
                        token.revertToUnspent();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
