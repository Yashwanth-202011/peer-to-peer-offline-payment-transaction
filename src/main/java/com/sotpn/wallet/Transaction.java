package com.sotpn.wallet;

/**
 * Represents a secure transaction transferring ownership of a token.
 */
public class Transaction {
    private String txId; // Not final for tampering test
    private final String tokenId;
    private final String senderId;
    private final String receiverId;
    private final long amount;
    private final long timestamp;
    private final String nonce;
    private String signature;

    /**
     * Constructs a new Transaction.
     * @param txId Unique transaction identifier (usually a hash).
     * @param tokenId ID of the token being transferred.
     * @param senderId Alias/ID of the sending entity.
     * @param receiverId Alias/ID of the receiving entity.
     * @param amount Amount transferred.
     * @param timestamp Creation timestamp.
     * @param nonce Cryptographic nonce to prevent replay attacks.
     * @param signature Cryptographic signature of the payload (Base64).
     */
    public Transaction(String txId, String tokenId, String senderId, String receiverId, long amount, long timestamp, String nonce, String signature) {
        this.txId = txId;
        this.tokenId = tokenId;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.amount = amount;
        this.timestamp = timestamp;
        this.nonce = nonce;
        this.signature = signature;
    }

    /**
     * Updates the transaction ID (useful during creation/tampering tests).
     * @param txId The new ID.
     */
    public void setTxId(String txId) {
        this.txId = txId;
    }

    /**
     * Updates the cryptographic signature.
     * @param signature Base64 encoded signature.
     */
    public void setSignature(String signature) {
        this.signature = signature;
    }

    /**
     * Generates the canonical string payload used for cryptographic signing and verification.
     * @return The pipe-delimited payload string.
     */
    public String toSigningPayload() {
        return String.format("%s|%s|%s|%s|%d|%d|%s", txId, tokenId, senderId, receiverId, amount, timestamp, nonce);
    }

    public String getTxId() {
        return txId;
    }

    public String getTokenId() {
        return tokenId;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public long getAmount() {
        return amount;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getNonce() {
        return nonce;
    }

    public String getSignature() {
        return signature;
    }

    // Builder-like copy method for signature assignment
    public Transaction withSignature(String signature) {
        return new Transaction(txId, tokenId, senderId, receiverId, amount, timestamp, nonce, signature);
    }
}
