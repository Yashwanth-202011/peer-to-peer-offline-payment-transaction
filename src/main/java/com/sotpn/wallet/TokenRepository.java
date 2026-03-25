package com.sotpn.wallet;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Handles the secure storage and lookup of offline tokens.
 */
public class TokenRepository {

    private final Map<String, Token> tokenStore = Collections.synchronizedMap(new HashMap<>());

    /**
     * Securely saves a token to the repository.
     * @param token The token to save.
     * @throws RuntimeException if a token with the same ID already exists.
     */
    public synchronized void save(Token token) {
        if (tokenStore.containsKey(token.getId())) {
            throw new RuntimeException("Duplicate token ID: " + token.getId());
        }
        tokenStore.put(token.getId(), token);
    }

    /**
     * Retrieves a token by its unique ID.
     * @param id Token identifier.
     * @return The Token object, or null if not found.
     */
    public synchronized Token findById(String id) {
        return tokenStore.get(id);
    }

    public synchronized long getAvailableBalance() {
        long balance = 0;
        for (Token token : tokenStore.values()) {
            if (token.isUnspent() && !token.isExpired()) {
                balance = Math.addExact(balance, token.getAmount());
            }
        }
        return balance;
    }

    public synchronized boolean hasSufficientFunds(long amount) {
        return getAvailableBalance() >= amount;
    }

    /**
     * Atomically selects and locks tokens that fulfill the requested amount.
     * Uses sorted locking based on token IDs to prevent deadlocks in concurrent environments.
     * @param amount The value to fulfill.
     * @return A list of newly LOCKED tokens.
     * @throws IllegalStateException if insufficient funds are available.
     */
    public synchronized List<Token> selectAndLockTokens(long amount) {
        List<Token> selected = new ArrayList<>();
        long currentSum = 0;

        List<Token> unspentTokens = tokenStore.values().stream()
                .filter(t -> t.isUnspent() && !t.isExpired())
                .collect(Collectors.toList());

        for (Token token : unspentTokens) {
            selected.add(token);
            currentSum = Math.addExact(currentSum, token.getAmount());
            if (currentSum >= amount) {
                break;
            }
        }

        if (currentSum < amount) {
            throw new IllegalStateException("Insufficient funds");
        }
        
        // Sort by ID before locking to prevent deadlocks
        selected.sort(Comparator.comparing(Token::getId));
        selected.forEach(Token::lock);
        return selected;
    }

    public synchronized void spendTokens(List<Token> tokens) {
        tokens.forEach(t -> {
            Token stored = tokenStore.get(t.getId());
            if (stored != null) stored.markAsSpent();
        });
    }

    public synchronized void unlockTokens(List<Token> tokens) {
        tokens.forEach(t -> {
            Token stored = tokenStore.get(t.getId());
            if (stored != null) stored.revertToUnspent();
        });
    }

    public synchronized boolean isConsistent() {
        for (Token t : tokenStore.values()) {
            if (t.getAmount() < 0) return false;
            if (t.getState() == null) return false;
            // SECURITY: Ensure locked tokens have a lock time
            if (t.isLocked() && t.getLastLockTime() <= 0) return false;
        }
        return true; 
    }

    public synchronized List<Token> cleanupExpiredTokens() {
        List<Token> expired = tokenStore.values().stream()
                .filter(Token::isExpired)
                .collect(Collectors.toList());
        
        for (Token t : expired) {
            tokenStore.remove(t.getId());
            SecurityLogger.logSecurityWarning("TOKEN-CLEANUP", "Removed expired token: " + t.getId());
        }
        return expired;
    }

    public synchronized boolean isUnlocked(String tokenId) {
        Token t = tokenStore.get(tokenId);
        return t != null && t.isUnspent();
    }

    public synchronized boolean allUnlocked() {
        return tokenStore.values().stream().allMatch(Token::isUnspent);
    }
}
