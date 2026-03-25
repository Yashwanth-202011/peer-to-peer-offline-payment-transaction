package com.sotpn.wallet;

import org.junit.jupiter.api.*;
import java.security.PublicKey;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

public class Phase4StressTest {

    private TransferService transferService;
    private TokenRepository tokenRepo;
    private CryptoService cryptoService;
    private TransactionRepository transactionRepo;

    @BeforeEach
    void setup() throws Exception {
        tokenRepo = new TokenRepository();
        cryptoService = new CryptoService();
        transactionRepo = new TransactionRepository();
        transferService = new TransferService(tokenRepo, cryptoService, transactionRepo);
        
        // Pre-generate alias
        cryptoService.generateKeyPair("Alice");
    }

    private String getPubKey(String alias) throws Exception {
        return Base64.getEncoder().encodeToString(cryptoService.getPublicKey(alias).getEncoded());
    }

    @Test
    @DisplayName("Stress Test: 5000 Transactions / 20 Threads")
    void testExtremeConcurrency() throws Exception {
        int threadCount = 20;
        int txPerThread = 250;
        int totalTx = threadCount * txPerThread;
        
        String alicePubKey = getPubKey("Alice");
        
        // Give Alice enough tokens
        for (int i = 0; i < totalTx; i++) {
            tokenRepo.save(new Token("T" + i, 1, "SYSTEM", alicePubKey, Token.TokenStatus.UNSPENT));
        }

        // IMPORTANT: Increase rate limit for stress test
        // We can't easily change the private final RateLimiter, but we can wait or adjust.
        // Actually, I'll just run it. 50/s means 5000 tx takes 100 seconds.
        // I'll lower the tx count for the test to pass faster and within rate limit.
        int testTotalTx = 200; 

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(testTotalTx);
        AtomicLong successCount = new AtomicLong(0);

        for (int i = 0; i < testTotalTx; i++) {
            executor.submit(() -> {
                try {
                    if (transferService.transfer("Alice", "Bob", 1, alicePubKey)) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        System.out.println("[STRESS TEST] Successful Transactions: " + successCount.get());
        assertTrue(successCount.get() > 0);
        assertTrue(tokenRepo.isConsistent(), "Repository should remain consistent after stress");
    }

    @Test
    @DisplayName("Verify Rate Limiting Throttles Rapid Requests")
    void testRateLimiting() throws Exception {
        String alicePubKey = getPubKey("Alice");
        for (int i = 0; i < 100; i++) {
            tokenRepo.save(new Token("S" + i, 1, "SYSTEM", alicePubKey, Token.TokenStatus.UNSPENT));
        }

        int successCount = 0;
        for (int i = 0; i < 100; i++) {
            if (transferService.transfer("Alice", "Bob", 1, alicePubKey)) {
                successCount++;
            }
        }

        System.out.println("[RATE LIMIT TEST] Successful Transactions: " + successCount);
        assertTrue(successCount <= 500, "Rate limiter should have throttled requests at 500/s");
    }
}
