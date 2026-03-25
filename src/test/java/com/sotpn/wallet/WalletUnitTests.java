package com.sotpn.wallet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.security.PublicKey;
import java.util.Base64;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class WalletUnitTests {

    private CryptoService crypto;
    private TokenRepository repo;
    private static final String TEST_ALIAS = "UserA";

    @BeforeEach
    public void setUp() throws Exception {
        crypto = new CryptoService();
        repo = new TokenRepository();
        crypto.generateKeyPair(TEST_ALIAS);
    }

    private String getTestPubKey() throws Exception {
        return Base64.getEncoder().encodeToString(crypto.getPublicKey(TEST_ALIAS).getEncoded());
    }

    @Test
    public void testTokenStateTransitionsSuccess() throws Exception {
        String key = getTestPubKey();
        Token token = new Token("T1", 10L, "BankA", key, Token.TokenStatus.UNSPENT);
        
        assertEquals(Token.TokenStatus.UNSPENT, token.getState());
        token.lock();
        assertEquals(Token.TokenStatus.LOCKED, token.getState());
        token.markAsSpent();
        assertEquals(Token.TokenStatus.SPENT, token.getState());
    }

    @Test
    public void testTokenLockingFailsIfAlreadyLocked() throws Exception {
        String key = getTestPubKey();
        Token token = new Token("T1", 10L, "BankA", key, Token.TokenStatus.UNSPENT);
        token.lock();
        assertThrows(IllegalStateException.class, token::lock);
    }
    
    @Test
    public void testTokenRevertFromLocked() throws Exception {
        String key = getTestPubKey();
        Token token = new Token("T1", 10L, "BankA", key, Token.TokenStatus.UNSPENT);
        token.lock();
        token.revertToUnspent();
        assertEquals(Token.TokenStatus.UNSPENT, token.getState());
    }

    @Test
    public void testRepositoryBalanceAndSelection() throws Exception {
        String key = getTestPubKey();
        repo.save(new Token("T1", 10L, "BankA", key, Token.TokenStatus.UNSPENT));
        repo.save(new Token("T2", 20L, "BankA", key, Token.TokenStatus.UNSPENT));
        
        assertEquals(30L, repo.getAvailableBalance());
        List<Token> selected = repo.selectAndLockTokens(15L);
        assertEquals(2, selected.size());
    }

    @Test
    public void testDoubleSpendingRaceCondition() throws Exception {
        String key = getTestPubKey();
        repo.save(new Token("T1", 50, "BankA", key, Token.TokenStatus.UNSPENT));
        TransferService service = new TransferService(repo, crypto, new TransactionRepository());

        ExecutorService executor = Executors.newFixedThreadPool(2);

        Callable<Boolean> tx1 = () -> service.transfer(TEST_ALIAS, "UserB", 50L, key);
        Callable<Boolean> tx2 = () -> service.transfer(TEST_ALIAS, "UserC", 50L, key);

        List<Future<Boolean>> results = executor.invokeAll(Arrays.asList(tx1, tx2));

        long successCount = 0;
        for (Future<Boolean> f : results) {
            if (f.get()) successCount++;
        }

        assertEquals(1, successCount);
        executor.shutdown();
    }
}
