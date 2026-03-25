package com.sotpn.wallet;

import java.util.UUID;

/**
 * Represents an offline digital token in the secure wallet.
 * A token goes through states: UNSPENT -> LOCKED -> SPENT
 */
public class Token {

    /**
     * Enumeration of possible token life-cycle states.
     */
    public enum TokenStatus {
        /** Token is available for spending. */
        UNSPENT,
        /** Token is currently reserved for an in-flight transaction. */
        LOCKED,
        /** Token has been successfully spent and cannot be reused. */
        SPENT
    }

    private final String id;
    private final long amount;
    private final String issuerId;
    private final String ownerPublicKey;
    private volatile TokenStatus state;
    private long lastLockTime = 0;
    private long expiryTimestamp = 0; // 0 means no expiry

    /**
     * Constructs a new Token with a random ID and UNSPENT state.
     * @param amount The value of the token.
     * @param issuerId The entity that issued the token.
     * @param ownerPublicKey The Base64 encoded public key of the current owner.
     */
    public Token(long amount, String issuerId, String ownerPublicKey) {
        this(UUID.randomUUID().toString(), amount, issuerId, ownerPublicKey, TokenStatus.UNSPENT);
    }

    /**
     * Constructs a system-issued token with a specific ID.
     * @param id Unique identifier for the token.
     * @param amount The value of the token.
     */
    public Token(String id, long amount) {
        this(id, amount, "SYSTEM", "UNKNOWN", TokenStatus.UNSPENT);
    }

    /**
     * Full constructor for a Token.
     * @param id Unique identifier.
     * @param amount Token value.
     * @param issuerId Issuing entity.
     * @param ownerPublicKey Owner's public key (Base64).
     * @param state Initial status.
     */
    public Token(String id, long amount, String issuerId, String ownerPublicKey, TokenStatus state) {
        this.id = id;
        this.amount = amount;
        this.issuerId = issuerId;
        this.ownerPublicKey = ownerPublicKey;
        this.state = state;
    }

    /**
     * Atomically locks the token for a transaction.
     * @throws IllegalStateException if the token is not UNSPENT.
     */
    public synchronized void lock() {
        if (state == TokenStatus.UNSPENT) {
            System.out.println("[TOKEN] Locking Token ID: " + id + " (Owner: " + ownerPublicKey + ", Amount: " + amount + ")");
            state = TokenStatus.LOCKED;
            lastLockTime = System.currentTimeMillis();
        } else {
            throw new IllegalStateException("Cannot lock token in state " + state + " (ID: " + id + ")");
        }
    }

    /**
     * Returns the timestamp when the token was last locked.
     * @return millisecond timestamp.
     */
    public long getLastLockTime() {
        return lastLockTime;
    }

    /**
     * Marks the token as permanently spent.
     * @throws IllegalStateException if the token is not currently LOCKED.
     */
    public synchronized void markAsSpent() {
        if (state == TokenStatus.LOCKED) {
            System.out.println("[TOKEN] Marking Token as SPENT: " + id);
            state = TokenStatus.SPENT;
        } else {
            throw new IllegalStateException("Cannot spend un-locked token");
        }
    }

    public synchronized void revertToUnspent() {
        if (state == TokenStatus.LOCKED) {
            System.out.println("[TOKEN] Reverting Token to UNSPENT: " + id);
            state = TokenStatus.UNSPENT;
        }
    }

    public boolean isLocked() {
        return state == TokenStatus.LOCKED;
    }

    public boolean isSpent() {
        return state == TokenStatus.SPENT;
    }

    public boolean isUnspent() {
        return state == TokenStatus.UNSPENT;
    }

    public String getId() {
        return id;
    }

    public long getAmount() {
        return amount;
    }

    public String getIssuerId() {
        return issuerId;
    }

    public String getOwnerPublicKey() {
        return ownerPublicKey;
    }

    public void setExpiry(long timestamp) {
        this.expiryTimestamp = timestamp;
    }

    public boolean isExpired() {
        return expiryTimestamp > 0 && System.currentTimeMillis() > expiryTimestamp;
    }

    public TokenStatus getState() {
        return state;
    }
}
