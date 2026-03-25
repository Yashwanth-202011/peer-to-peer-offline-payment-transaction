package com.sotpn.wallet;

import java.util.*;

/**
 * Securely stores processed transactions and prevents double-spending via replay protection.
 */
public class TransactionRepository {
    private final Set<String> processedTxIds = Collections.synchronizedSet(new HashSet<>());
    private final List<Transaction> transactions = Collections.synchronizedList(new ArrayList<>());

    /**
     * Atomically saves a transaction if it hasn't been processed before.
     * @param tx The transaction to record.
     * @return true if saved successfully, false if a replay was detected.
     */
    public synchronized boolean save(Transaction tx) {
        if (processedTxIds.contains(tx.getTxId())) {
            return false; // Replay detected
        }
        processedTxIds.add(tx.getTxId());
        transactions.add(tx);
        return true;
    }

    /**
     * Returns a copy of all recorded transactions.
     * @return List of Transactions.
     */
    public List<Transaction> getAll() {
        return new ArrayList<>(transactions);
    }
}
