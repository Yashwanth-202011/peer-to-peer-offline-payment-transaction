package com.sotpn.wallet;

import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

/**
 * Handles offline cryptography.
 */
public class CryptoService {

    private final KeyProtectionService keyProtectionService;

    /**
     * Default constructor initializing with a simulated HSM provider.
     */
    public CryptoService() {
        this.keyProtectionService = new SimulatedHSM();
    }

    /**
     * Constructor allowing injection of a specific key protection service.
     * @param keyProtectionService The implementation of key storage/signing.
     */
    public CryptoService(KeyProtectionService keyProtectionService) {
        this.keyProtectionService = keyProtectionService;
    }

    /**
     * Generates a new EC key pair within the secure storage and returns the public key.
     * @param alias Identifying name for the key pair.
     * @return The generated PublicKey.
     */
    public PublicKey generateKeyPair(String alias) {
        try {
            return keyProtectionService.generateKeyPair(alias);
        } catch (Exception e) {
            throw new RuntimeException("Key generation failed", e);
        }
    }

    /**
     * Retrieves an existing public key from the secure storage by alias.
     * @param alias Identifying name.
     * @return The PublicKey object.
     */
    public PublicKey getPublicKey(String alias) {
        try {
            return keyProtectionService.getPublicKey(alias);
        } catch (Exception e) {
            throw new RuntimeException("Failed to get public key for: " + alias, e);
        }
    }

    /**
     * Signs data using the private key associated with the given alias.
     * The private key itself is NEVER exposed.
     * @param alias Alias of the key to use.
     * @param data Data to sign.
     * @return byte array of the ECDSA signature.
     */
    public byte[] signData(String alias, byte[] data) {
        try {
            return keyProtectionService.sign(alias, data);
        } catch (Exception e) {
            throw new RuntimeException("Signing failed", e);
        }
    }

    /**
     * Verifies a raw ECDSA signature given a public key.
     * @param publicKey Key to use for verification.
     * @param data Original data.
     * @param signature Signature bytes.
     * @return true if valid.
     */
    public boolean verifySignature(PublicKey publicKey, byte[] data, byte[] signature) {
        try {
            Signature ecdsaVerify = Signature.getInstance("SHA256withECDSA");
            ecdsaVerify.initVerify(publicKey);
            ecdsaVerify.update(data);
            return ecdsaVerify.verify(signature);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Verifies the cryptographic integrity of a Transaction using a Base64 public key string.
     * @param tx Transaction to verify.
     * @param publicKeyStr Base64 encoded X.509 public key.
     * @return true if the signature matches the transaction payload.
     */
    public boolean verify(Transaction tx, String publicKeyStr) {
        if (tx.getSignature() == null) return false;
        try {
            byte[] sigBytes = Base64.getDecoder().decode(tx.getSignature());
            PublicKey publicKey = decodePublicKey(publicKeyStr);
            return verifySignature(publicKey, tx.toSigningPayload().getBytes(StandardCharsets.UTF_8), sigBytes);
        } catch (Exception e) {
            return false;
        }
    }

    public PublicKey decodePublicKey(String keyStr) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(keyStr);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("EC");
        return kf.generatePublic(spec);
    }

    public String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
