# PRIVATE: VaultDeregistration_IntegTest Task

## Task Understanding
- Create integration tests for vault deregistration
- Change behavior: deregister unregistered vault should THROW instead of returning null
- This is more explicit and follows fail-fast principle

## Codebase Recon
- VaultInternalAPI interface at: `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt`
- VaultInternalAPIImpl at: `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
- Existing test: `VaultRegistration_IntegTest.kt` - has deregistration tests that need updating
- Exception pattern: extend `NonRetryableException` (like `VaultRootMdMalformedException`)
- VaultNotFoundException exists but is for different purpose (when vault cannot be found for operations)

## Plan

**Goal**: Create VaultDeregistration_IntegTest with proper tests and update impl to throw on unregistered vault

**Steps**:
1. [x] Create `VaultNotRegisteredException` exception class
2. [x] Update `VaultInternalAPI.deregister` signature: `Vault?` -> `Vault`
3. [x] Update `VaultInternalAPIImpl.deregister` to throw `VaultNotRegisteredException`
4. [x] Update test in `VaultRegistration_IntegTest.kt` (line 277-293) to expect exception
5. [x] Create `VaultDeregistration_IntegTest.kt` with all scenarios
6. [x] Run tests to verify

**Files touched**:
- NEW: `thorgCore/src/commonMain/kotlin/com/thorg/core/exception/VaultNotRegisteredException.kt`
- MODIFY: `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt`
- MODIFY: `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
- MODIFY: `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt`
- NEW: `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_IntegTest.kt`

## Current State
COMPLETED - All steps done, all tests passing.
