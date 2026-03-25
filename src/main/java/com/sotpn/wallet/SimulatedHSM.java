package com.sotpn.wallet;

import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.util.HashMap;
import java.util.Map;

/**
 * A software-based simulation of a Hardware Security Module (HSM).
 * It encapsulates private keys in a private memory-only map, providing 
 * cryptographic services via aliases without exposing sensitive key material.
 */
public class SimulatedHSM implements KeyProtectionService {
    private final Map<String, PrivateKey> privateKeyStorage = new HashMap<>();
    private final Map<String, PublicKey> publicKeyStorage = new HashMap<>();

    /**
     * Generates a new P-256 (secp256r1) EC key pair.
     * @param alias Identifying name for the key.
     * @return The public key.
     * @throws Exception on generation errors.
     */
    @Override
    public synchronized PublicKey generateKeyPair(String alias) throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("EC");
        keyGen.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair pair = keyGen.generateKeyPair();
        
        privateKeyStorage.put(alias, pair.getPrivate());
        publicKeyStorage.put(alias, pair.getPublic());
        
        return pair.getPublic();
    }

    /**
     * Signs data using SHA256withECDSA and the key associated with the alias.
     * @param alias The key alias.
     * @param data Data to sign.
     * @return Signature bytes.
     * @throws Exception if key not found or error.
     */
    @Override
    public synchronized byte[] sign(String alias, byte[] data) throws Exception {
        PrivateKey privateKey = privateKeyStorage.get(alias);
        if (privateKey == null) {
            throw new IllegalArgumentException("No key found for alias: " + alias);
        }

        Signature ecdsaSign = Signature.getInstance("SHA256withECDSA");
        ecdsaSign.initSign(privateKey);
        ecdsaSign.update(data);
        return ecdsaSign.sign();
    }

    /**
     * Retrieves the public key for an alias.
     * @param alias The key alias.
     * @return The public key or null if missing.
     */
    @Override
    public synchronized PublicKey getPublicKey(String alias) throws Exception {
        return publicKeyStorage.get(alias);
    }
}
