package com.sotpn.wallet;

import org.junit.jupiter.api.*;
import java.security.PublicKey;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

public class TransferServiceTest {

    private TransferService transferService;
    private TokenRepository tokenRepo;
    private CryptoService cryptoService;
    private TransactionRepository transactionRepo;

    private static final String TEST_ALIAS = "UserA";

    @BeforeEach
    void setup() throws Exception {
        tokenRepo = new TokenRepository();
        cryptoService = new CryptoService();
        transactionRepo = new TransactionRepository();
        transferService = new TransferService(tokenRepo, cryptoService, transactionRepo);
        
        cryptoService.generateKeyPair(TEST_ALIAS);
        cryptoService.generateKeyPair("UserB");
    }

    private String getPubKey(String alias) throws Exception {
        return Base64.getEncoder().encodeToString(cryptoService.getPublicKey(alias).getEncoded());
    }

    @Test
    void testSimpleTransferSuccess() throws Exception {
        String key = getPubKey(TEST_ALIAS);
        tokenRepo.save(new Token("T1", 50, "SYSTEM", key, Token.TokenStatus.UNSPENT));

        boolean result = transferService.transfer(TEST_ALIAS, "UserB", 50, key);

        assertTrue(result);
    }

    @Test
    void testSignatureTampering() throws Exception {
        String key = getPubKey(TEST_ALIAS);
        tokenRepo.save(new Token("T1", 50, "SYSTEM", key, Token.TokenStatus.UNSPENT));
        
        var tx = transferService.prepareTransaction(TEST_ALIAS, "UserB", "T1", 50);
        tx.setTxId("tampered");
        assertFalse(cryptoService.verify(tx, key), "Tampered txId should invalidate signature");
    }

    @Test
    void testConcurrencyExtreme() throws Exception {
        String key = getPubKey(TEST_ALIAS);
        
        // FIX: Provide many small tokens to avoid locking bottleneck
        int totalUnits = 200;
        for (int i = 0; i < totalUnits; i++) {
            tokenRepo.save(new Token("T" + i, 5, "SYSTEM", key, Token.TokenStatus.UNSPENT));
        }

        int threadCount = 10;
        int transfersPerThread = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount * transfersPerThread);
        AtomicLong successCount = new AtomicLong(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                for (int j = 0; j < transfersPerThread; j++) {
                    try {
                        if (transferService.transfer(TEST_ALIAS, "UserB", 1, key)) {
                            successCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        latch.countDown();
                    }
                }
            });
        }

        latch.await(15, TimeUnit.SECONDS);
        executor.shutdown();

        assertEquals(200, successCount.get(), "Some transfers failed despite sufficient funds and independent tokens");
    }

    @Test
    void testDeadlockPrevention() throws Exception {
        String key = getPubKey(TEST_ALIAS);
        tokenRepo.save(new Token("T1", 100, "SYSTEM", key, Token.TokenStatus.UNSPENT));
        tokenRepo.save(new Token("T2", 100, "SYSTEM", key, Token.TokenStatus.UNSPENT));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        Future<Boolean> f1 = executor.submit(() -> {
            barrier.await();
            try {
                transferService.lockTokens("T1", "T2");
                return true;
            } catch (IllegalStateException e) {
                return false;
            }
        });

        Future<Boolean> f2 = executor.submit(() -> {
            barrier.await();
            try {
                transferService.lockTokens("T2", "T1");
                return true;
            } catch (IllegalStateException e) {
                return false;
            }
        });

        boolean r1 = f1.get(5, TimeUnit.SECONDS);
        boolean r2 = f2.get(5, TimeUnit.SECONDS);
        
        assertTrue(r1 ^ r2, "Exactly one thread should have successfully locked the tokens");
        executor.shutdown();
    }
}
