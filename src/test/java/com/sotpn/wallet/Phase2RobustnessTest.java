package com.sotpn.wallet;

import org.junit.jupiter.api.*;
import java.security.PublicKey;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

public class Phase2RobustnessTest {

    private TransferService transferService;
    private TokenRepository tokenRepo;
    private CryptoService cryptoService;
    private TransactionRepository transactionRepo;
    private RecoveryService recoveryService;
    
    private static final String SENDER_ALIAS = "Alice";

    @BeforeEach
    void setup() throws Exception {
        tokenRepo = new TokenRepository();
        cryptoService = new CryptoService();
        transactionRepo = new TransactionRepository();
        recoveryService = new RecoveryService(tokenRepo);
        transferService = new TransferService(tokenRepo, cryptoService, transactionRepo);
        
        cryptoService.generateKeyPair(SENDER_ALIAS);
    }

    private String getSenderPubKey() throws Exception {
        return Base64.getEncoder().encodeToString(cryptoService.getPublicKey(SENDER_ALIAS).getEncoded());
    }

    @Test
    void testInputValidationEmptyIds() throws Exception {
        String key = getSenderPubKey();
        assertFalse(transferService.transfer("", "Bob", 100, key));
        assertFalse(transferService.transfer(SENDER_ALIAS, "", 100, key));
        assertFalse(transferService.transfer(SENDER_ALIAS, "Bob", 100, ""));
    }

    @Test
    void testAtomicRollbackOnSignatureFailure() throws Exception {
        String key = getSenderPubKey();
        tokenRepo.save(new Token("T1", 100, "SYSTEM", key, Token.TokenStatus.UNSPENT));
        
        // Try to transfer with WRONG KEY
        boolean result = transferService.transfer(SENDER_ALIAS, "Bob", 100, "WRONG_KEY_STRING");
        
        assertFalse(result);
        assertTrue(tokenRepo.isUnlocked("T1"), "Token should have been unlocked after failed signature verification");
    }

    @Test
    void testRecoveryWithTimeout() throws InterruptedException, Exception {
        String key = getSenderPubKey();
        tokenRepo.save(new Token("T1", 100, "SYSTEM", key, Token.TokenStatus.UNSPENT));
        
        transferService.simulateCrashAfterLock("T1");
        assertFalse(tokenRepo.isUnlocked("T1"));
        
        recoveryService.recover();
        assertFalse(tokenRepo.isUnlocked("T1"));
        
        Thread.sleep(6000); 
        recoveryService.recover();
        
        assertTrue(tokenRepo.isUnlocked("T1"), "RecoverService failed to unlock stale token after timeout");
    }
}
