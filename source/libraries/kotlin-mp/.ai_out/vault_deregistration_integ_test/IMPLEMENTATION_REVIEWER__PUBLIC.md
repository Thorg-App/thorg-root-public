# Review: vault_deregistration_integ_test

## Summary

**Status: APPROVED**

The implementation correctly addresses both original requirements:
1. Throwing `VaultNotRegisteredException` when attempting to deregister an unregistered vault
2. Verifying that deregistration properly updates WorkspaceConfigJson and removes the vault from `getVaultsForDeregistration()`

The code follows established patterns in the codebase, uses proper exception hierarchy, and has comprehensive test coverage.

## No CRITICAL Issues

No security, correctness, or data loss issues identified.

## No IMPORTANT Issues

The implementation follows the established patterns and CLAUDE.md standards.

## Suggestions (Non-blocking)

### 1. Minor: Consider adding `shouldOmitStackTraceFromLogging` to `VaultAlreadyExistsException` for consistency

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/exception/VaultAlreadyExistsException.kt`

The new `VaultNotRegisteredException` follows the pattern from `VaultRootMdMalformedException` with `shouldOmitStackTraceFromLogging = true`. However, `VaultAlreadyExistsException` (a similar user-caused scenario) does not have this override. Consider aligning these for consistency.

This is a pre-existing inconsistency, not introduced by this change, so it is not blocking.

### 2. Consider: The test in VaultRegistration_IntegTest at lines 277-293 is now duplicated

**Files**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt` (lines 277-293)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_IntegTest.kt` (lines 26-44)

Both test files now contain a test for "GIVEN vault NOT registered, WHEN deregistering, THEN throws VaultNotRegisteredException". The implementor created a separate test file for deregistration (following SRP), but the original test case was kept in the registration test file.

Having the test in both places is acceptable (coverage redundancy is fine), but you could remove the duplicate from `VaultRegistration_IntegTest.kt` since deregistration tests now have their own dedicated file.

## Documentation Updates Needed

None required. The KDoc on the interface and implementation are succinct and accurate.

## Overall Assessment

The implementation is clean, follows established patterns, and provides good test coverage. The decision to throw an exception rather than return null is well-reasoned (fail-fast, explicit behavior). The exception hierarchy is correct (extends `NonRetryableException` which extends `AsgardBaseException`).

Key strengths:
- Follows existing vault exception patterns
- Comprehensive integration tests covering all requirements
- Clean separation of deregistration tests into dedicated file
- Proper use of structured logging with `Val` and `ValType`
