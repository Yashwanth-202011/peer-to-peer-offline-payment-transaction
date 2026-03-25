# Manual Test Cases: SOTPN Secure Wallet

These test cases cover the manual verification of the Secure Offline Token-Based Payment Network (SOTPN) Wallet Module.

## Setup & Pre-conditions
- App installed on two physical Android devices (Device A: Sender, Device B: Receiver).
- Device A has a balance of tokens (e.g., 5 tokens of value 10 each = Total 50).
- Device B has a balance of 0.
- Both devices must be completely disconnected from the Internet (Airplane mode ON, Bluetooth/Wi-Fi Direct ON).

---

### Test Suite 1: Wallet Initialization & Key Generation

**TC1.1: First-time Wallet Setup**
*   **Action**: Launch the app for the very first time.
*   **Expected**: The app generates a new ECDSA key pair in the Android Keystore. The public key is successfully generated and displayed or stored.
*   **Pass/Fail Criteria**: No crashes. Logs show key creation.

**TC1.2: Persistent Key Storage**
*   **Action**: Force close the app and reopen.
*   **Expected**: The app does not generate a new key pair. It retrieves the existing public key from the Keystore.
*   **Pass/Fail Criteria**: The public key remains identical to TC1.1.

---

### Test Suite 2: Token Storage & State Management

**TC2.1: View Available Balance**
*   **Action**: Open the wallet dashboard on Device A.
*   **Expected**: Display shows 50 available. All 5 tokens are in the `UNSPENT` state.
*   **Pass/Fail Criteria**: Balance matches the sum of all `UNSPENT` tokens.

**TC2.2: Identify Insufficient Funds**
*   **Action**: On Device A, attempt to initiate a transfer of 60 to Device B.
*   **Expected**: The app immediately throws an "Insufficient funds" error and prevents the transaction object from being generated.
*   **Pass/Fail Criteria**: No tokens change state. Balance remains 50.

---

### Test Suite 3: Offline Transaction Flow (Create -> Lock -> Spend)

**TC3.1: Valid Token Selection & Locking (Prepare Phase)**
*   **Action**: Device A initiates a transfer of 10 to Device B.
*   **Expected**: 
    - The app selects one token (value 10).
    - The token state changes from `UNSPENT` to `LOCKED`.
    - The available balance shown drops to 40.
*   **Pass/Fail Criteria**: Token cannot be selected for any new concurrent transactions.

**TC3.2: Transaction Generation & Signing (Commit Phase)**
*   **Action**: Continue the transfer from TC3.1.
*   **Expected**:
    - A unique `nonce` (UUID) is generated.
    - A `tx_id` is generated via SHA-256(token_id + sender + receiver + timestamp + nonce).
    - The transaction payload is signed via the Keystore private key.
*   **Pass/Fail Criteria**: The resulting Transaction object has a valid Base-64 signature and a valid SHA-256 tx_id.

**TC3.3: Finalizing Transfer (Receiver ACK)**
*   **Action**: Device B successfully receives the transaction and sends an ACK back to Device A.
*   **Expected**: On Device A, the `LOCKED` token is marked as `SPENT`. It is permanently removed from the available balance.
*   **Pass/Fail Criteria**: Token state is `SPENT`. Balance is 40.

**TC3.4: Reverting Failed Transfer**
*   **Action**: Device A initiates a transfer, the token is `LOCKED`, but the BLE connection fails (no ACK from Device B).
*   **Expected**: After a timeout, Device A reverts the transaction. The token state changes from `LOCKED` back to `UNSPENT`.
*   **Pass/Fail Criteria**: Available balance returns to 50. Token can be used again.

---

### Test Suite 4: Cryptographic Verification (Simulating Backend/Receiver)

**TC4.1: Valid Signature Verification**
*   **Action**: Device B attempts to `verifyLocally()` the signed transaction payload using Device A's public key.
*   **Expected**: The ECDSA signature is validated successfully against the SHA-256 hashed payload.
*   **Pass/Fail Criteria**: Verification returns TRUE.

**TC4.2: Tampered Payload Rejection**
*   **Action**: Intercept the transaction payload and modify the `amount`, `receiverId`, or `nonce` before sending it to Device B (or manually mutate it).
*   **Expected**: Device B attempts to `verifyLocally()`. 
*   **Pass/Fail Criteria**: Verification returns FALSE. Transaction is rejected.

**TC4.3: Double Spend Prevention (Nonce/TxId duplication)**
*   **Action**: Re-broadcast the exact same Transaction object (same tx_id, same nonce, valid signature) to Device B or the sync server.
*   **Expected**: The receiver or backend detects the duplicate `tx_id` / `nonce`.
*   **Pass/Fail Criteria**: The second transaction is rejected as a replay attack.
