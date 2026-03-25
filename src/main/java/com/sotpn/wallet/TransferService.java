package com.sotpn.wallet;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class TransferService {
    private final TokenRepository tokenRepo;
    private final CryptoService cryptoService;
    private final TransactionRepository transactionRepo;
    private boolean simulateCrash = false;
    private boolean simulateFailure = false;
    private final RateLimiter rateLimiter;

    /**
     * Constructs a TransferService with necessary repositories and services.
     * Initializes the rate limiter with a default of 500 requests per second per user.
     * @param tokenRepo Repository for token state management.
     * @param cryptoService Service for cryptographic signing and verification.
     * @param transactionRepo Repository for transaction audit logs.
     */
    public TransferService(TokenRepository tokenRepo, CryptoService cryptoService, TransactionRepository transactionRepo) {
        this.tokenRepo = tokenRepo;
        this.cryptoService = cryptoService;
        this.transactionRepo = transactionRepo;
        this.rateLimiter = new RateLimiter(500, 1000); 
    }

    /**
     * Executes a token transfer between two users using a legacy/default key alias.
     * @param senderId ID of the sender.
     * @param receiverId ID of the receiver.
     * @param amount Total value to transfer.
     * @return true if the transfer was successful.
     */
    public boolean transfer(String senderId, String receiverId, long amount) {
        return transfer(senderId, receiverId, amount, "LEGACY_KEY");
    }

    /**
     * Executes a secure token transfer between two users.
     * Enforces rate limiting, ownership validation, and cryptographic signing.
     * @param senderId Alias/ID of the sender.
     * @param receiverId Alias/ID of the receiver.
     * @param amount Total value to transfer.
     * @param senderPublicKey Base64 encoded public key of the sender for ownership verification.
     * @return true if the transfer was successful and recorded.
     */
    public boolean transfer(String senderId, String receiverId, long amount, String senderPublicKey) {
        if (!rateLimiter.tryAcquire(senderId)) {
            SecurityLogger.logSecurityWarning("RATE_LIMIT_EXCEEDED", "Sender: " + senderId);
            return false;
        }

        SecurityLogger.logSecurityEvent("TRANSFER_START", String.format("%s -> %s (Amount: %d)", senderId, receiverId, amount));
        
        if (amount <= 0) return false;
        if (senderId == null || senderId.isEmpty() || receiverId == null || receiverId.isEmpty() || senderPublicKey == null || senderPublicKey.isEmpty()) {
            return false;
        }
        
        if (!tokenRepo.hasSufficientFunds(amount)) return false;

        List<Token> tokens = null;
        try {
            tokens = tokenRepo.selectAndLockTokens(amount);
        
            for (Token token : tokens) {
                String ownerKey = token.getOwnerPublicKey();
                if (!ownerKey.equals(senderPublicKey)) {
                    SecurityLogger.logSecurityWarning("OWNERSHIP_MISMATCH", "Token: " + token.getId());
                    tokenRepo.unlockTokens(tokens);
                    return false;
                }
                if (token.isExpired()) {
                    tokenRepo.unlockTokens(tokens);
                    return false;
                }
            }
            
            if (simulateCrash) return false;
            if (simulateFailure) {
                tokenRepo.unlockTokens(tokens);
                return false;
            }

            for (Token token : tokens) {
                Transaction finalTx = prepareTransaction(senderId, receiverId, token.getId(), token.getAmount());
                if (!transactionRepo.save(finalTx)) {
                    throw new RuntimeException("Replay detected");
                }
                if (!cryptoService.verify(finalTx, senderPublicKey)) {
                    throw new RuntimeException("Invalid signature");
                }
            }

            tokenRepo.spendTokens(tokens);
            SecurityLogger.logSecurityEvent("TRANSFER_SUCCESS", String.format("%s -> %s (Amount: %d)", senderId, receiverId, amount));
            return true;

        } catch (Exception e) {
            if (tokens != null) tokenRepo.unlockTokens(tokens);
            SecurityLogger.logSecurityWarning("TRANSFER_FAILURE", e.getMessage());
            return false;
        }
    }

    /**
     * Prepares a signed Transaction object for a specific token transfer.
     * @param senderId Alias of the sender (used for alias-based signing).
     * @param receiverId ID of the receiver.
     * @param tokenId ID of the token being spent.
     * @param amount Value being transferred.
     * @return A fully populated and signed Transaction object.
     */
    public Transaction prepareTransaction(String senderId, String receiverId, String tokenId, long amount) {
        long timestamp = System.currentTimeMillis();
        String nonce = UUID.randomUUID().toString();
        
        Transaction tx = new Transaction("", tokenId, senderId, receiverId, amount, timestamp, nonce, "");
        String txId = cryptoService.sha256(tx.toSigningPayload());
        tx.setTxId(txId);

        byte[] sigBytes = cryptoService.signData(senderId, tx.toSigningPayload().getBytes(StandardCharsets.UTF_8));
        String signature = Base64.getEncoder().encodeToString(sigBytes);
        tx.setSignature(signature);
        
        return tx;
    }

    public void simulateCrashAfterLock(String tokenId) {
        Token token = tokenRepo.findById(tokenId);
        if (token != null) token.lock();
        this.simulateCrash = true;
    }

    public void simulateFailureMidProcess() {
        this.simulateFailure = true;
    }

    public void lockTokens(String... ids) {
        List<String> sortedIds = Arrays.asList(ids);
        Collections.sort(sortedIds);
        
        for (String id : sortedIds) {
            Token t = tokenRepo.findById(id);
            if (t != null) {
                t.lock();
            }
        }
    }
}
