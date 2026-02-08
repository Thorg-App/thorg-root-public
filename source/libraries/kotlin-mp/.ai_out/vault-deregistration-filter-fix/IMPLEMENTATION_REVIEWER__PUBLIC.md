# vault-deregistration-filter-fix - Review

## Summary

The fix correctly addresses a bug where `VaultInternalAPIImpl.getVaultsForDeregistration()` was returning ALL vaults from recent history (including deregistered ones) instead of only REGISTERED vaults.

**Files Modified:**
1. `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt` - Added filtering
2. `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_WithVisitHistory_IntegTest.kt` - New test

**Overall Assessment:** APPROVED with no blocking issues.

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

None.

---

## APPROVED

### 1. Fix Correctness
The fix at lines 153-159 of `VaultInternalAPIImpl.kt` is correct:
```kotlin
override suspend fun getVaultsForDeregistration(): List<Vault> {
  val recentlyUsedVaults = recentVaultsProvider.getRecentlyUsedVaultsImperfectly()
  val registeredVaults = vaultManager.getVaults().toSet()
  return recentlyUsedVaults
    .filter { it in registeredVaults }
    .reversed()
}
```

- Uses `.toSet()` for O(1) lookup - good performance choice
- Filtering preserves the ordering from recent usage before reversing
- Uses existing `vaultManager` dependency (no new constructor params needed)

### 2. Test Quality
The new test `VaultDeregistration_WithVisitHistory_IntegTest` properly:
- Creates a vault, visits a note in it, then deregisters the vault
- Verifies the vault WAS in the list before deregistration (good pre-condition check)
- Verifies the vault is NOT in the list after deregistration
- Uses proper test patterns (ThorgKernelDescribeSpec, GIVEN/WHEN/THEN)
- Has clear KDoc explaining the purpose and the ERROR log handling

### 3. Error Log Handling
The test correctly configures `AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove(LogLevel.FATAL)` with a clear comment explaining WHY ERROR logs are allowed. This is appropriate because async visit persistence may fail when a vault is deregistered mid-operation.

### 4. KISS Compliance
The fix is minimal and focused - only adds the necessary filtering without over-engineering.

### 5. DRY Compliance
No knowledge duplication introduced.

### 6. No Regressions
The fix preserves existing behavior for registered vaults - they still appear in the correct order (reversed from recent usage).

---

## Suggestions

### 1. (Optional) Consider testing the ordering invariant
The current test only verifies exclusion. A future enhancement could verify that the ordering is preserved correctly for remaining vaults after deregistration. However, this is covered by existing tests in `GetVaultsForDeregistration_IntegTest.kt`, so not strictly necessary.

---

## Documentation Updates Needed

None required. The code is self-explanatory and the test KDoc adequately documents the edge case being tested.

---

## Verdict

**APPROVED** - The implementation correctly fixes the bug with a minimal, well-tested change that follows project standards.
