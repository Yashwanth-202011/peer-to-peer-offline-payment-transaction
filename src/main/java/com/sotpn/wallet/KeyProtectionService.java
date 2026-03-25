package com.sotpn.wallet;

import java.security.PublicKey;

/**
 * Interface for hardware-backed or simulated key protection.
 * This service handles sensitive cryptographic operations (key generation and signing)
 * in a way that prevents the application from directly accessing private keys.
 */
public interface KeyProtectionService {
    /**
     * Generates a new EC key pair within the secure module and returns the public key.
     * @param alias Identifying name for the key pair.
     * @return The generated PublicKey.
     * @throws Exception if key generation fails.
     */
    PublicKey generateKeyPair(String alias) throws Exception;

    /**
     * Signs data using the private key associated with the given alias.
     * The private key NEVER leaves the secure module/implementation.
     * @param alias Alias identifying the key to use.
     * @param data Raw data bytes to be signed.
     * @return The ECDSA signature bytes.
     * @throws Exception if signing fails or key is missing.
     */
    byte[] sign(String alias, byte[] data) throws Exception;

    /**
     * Retrieves an existing public key from the secure storage by alias.
     * @param alias Identifying name.
     * @return The PublicKey object.
     * @throws Exception if the alias is not found.
     */
    PublicKey getPublicKey(String alias) throws Exception;
}
