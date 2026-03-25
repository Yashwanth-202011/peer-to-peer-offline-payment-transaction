# 1. Hardware / Key Protection Layer (Root Layer)

**Purpose**: Protect private keys from extraction

**Components**:
- Android Keystore / Secure Enclave
- Hardware-backed key storage

**What it secures**:
- Private key generation
- Private key storage

**Risk if broken**:
- Full system compromise (attacker can sign transactions)
