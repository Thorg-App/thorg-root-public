# PUBLIC: VaultDeregistration_IntegTest Task

## Summary of Changes

Changed vault deregistration behavior to be **fail-fast** and **explicit**: deregistering an unregistered vault now throws `VaultNotRegisteredException` instead of returning `null`.

This follows the principle of being explicit - throwing an exception clearly communicates an error condition rather than silently returning null, which could mask bugs.

## Files Created

### 1. `thorgCore/src/commonMain/kotlin/com/thorg/core/exception/VaultNotRegisteredException.kt`
New exception class thrown when attempting to de-register a vault that is not currently registered.
- Extends `NonRetryableException`
- Omits stack trace from logging (expected user scenario)
- Follows pattern established by `VaultRootMdMalformedException`

### 2. `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_IntegTest.kt`
New integration test file with 4 test scenarios:
- **GIVEN vault NOT registered, THEN throws VaultNotRegisteredException**
- **GIVEN vault WAS registered AND deregistered, THEN WorkspaceConfigJson updated**
- **GIVEN vault WAS registered AND deregistered, THEN getVaultsForDeregistration() excludes it**
- **GIVEN vault WAS registered AND deregistered, THEN kernel.workspace().getVaults() excludes it**

## Files Modified

### 1. `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt`
- Changed `deregister` return type from `Vault?` to `Vault`
- Updated KDoc to document `@throws VaultNotRegisteredException`

### 2. `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
- Added import for `VaultNotRegisteredException`
- Changed `deregister` to throw exception when vault is not found
- Removed logging for "vault not found" case (now throws instead)
- Return type now non-nullable

### 3. `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt`
- Added import for `VaultNotRegisteredException`
- Updated test at lines 277-293: changed from checking `result shouldBe null` to `shouldThrow<VaultNotRegisteredException>`
- Updated test at lines 261-273: removed `shouldNotBe null` check and `!!` operator (return type is now non-nullable)

## Decisions Made

1. **Exception vs. returning null**: Chose to throw exception because it follows fail-fast principle and is more explicit. Returning null can mask bugs and requires null-checking at call sites.

2. **Exception type**: Created `VaultNotRegisteredException` (not reusing `VaultNotFoundException`) because:
   - `VaultNotFoundException` is for operations on a vault that should exist
   - `VaultNotRegisteredException` specifically indicates a registration state issue

3. **Stack trace omission**: Set `shouldOmitStackTraceFromLogging = true` because this is an expected user-caused scenario (like other vault exceptions in the codebase).

4. **Separate test file**: Created `VaultDeregistration_IntegTest.kt` separate from `VaultRegistration_IntegTest.kt` to follow SRP - each file focuses on one aspect of vault lifecycle.

## Test Results

All tests pass:
- `VaultDeregistration_IntegTest` - 4 tests pass
- `VaultRegistration_IntegTest` - all existing tests pass with updated behavior
