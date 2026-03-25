package com.sotpn.wallet;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

public class Phase3MonitoringTest {

    private TransferService transferService;
    private TokenRepository tokenRepo;
    private CryptoService cryptoService;
    private TransactionRepository transactionRepo;

    @BeforeEach
    void setup() {
        tokenRepo = new TokenRepository();
        cryptoService = new CryptoService();
        transactionRepo = new TransactionRepository();
        transferService = new TransferService(tokenRepo, cryptoService, transactionRepo);
    }

    @Test
    void testTokenExpiryPreventsSelection() {
        Token t1 = new Token("T1", 100, "SYSTEM", "ALICE_KEY", Token.TokenStatus.UNSPENT);
        t1.setExpiry(System.currentTimeMillis() - 1000); // Already expired
        tokenRepo.save(t1);

        assertFalse(tokenRepo.hasSufficientFunds(100), "Expired token should not contribute to available balance");
        
        Exception exception = assertThrows(IllegalStateException.class, () -> {
            tokenRepo.selectAndLockTokens(100);
        });
        assertEquals("Insufficient funds", exception.getMessage());
    }

    @Test
    void testCleanupExpiredTokens() {
        Token t1 = new Token("T1", 100, "SYSTEM", "ALICE_KEY", Token.TokenStatus.UNSPENT);
        t1.setExpiry(System.currentTimeMillis() - 1000); // Expired
        tokenRepo.save(t1);
        
        Token t2 = new Token("T2", 200, "SYSTEM", "ALICE_KEY", Token.TokenStatus.UNSPENT);
        t2.setExpiry(System.currentTimeMillis() + 100000); // Not expired
        tokenRepo.save(t2);

        List<Token> cleaned = tokenRepo.cleanupExpiredTokens();
        assertEquals(1, cleaned.size());
        assertEquals("T1", cleaned.get(0).getId());
        assertNull(tokenRepo.findById("T1"));
        assertNotNull(tokenRepo.findById("T2"));
    }

    @Test
    void testRepositoryIntegrityCheck() {
        Token t1 = new Token("T1", 100, "SYSTEM", "ALICE_KEY", Token.TokenStatus.LOCKED);
        // LOCKED token with NO lock time (should be caught by integrity check)
        tokenRepo.save(t1);
        
        assertFalse(tokenRepo.isConsistent(), "Integrity check should fail for LOCKED token without timestamp");
    }
}
