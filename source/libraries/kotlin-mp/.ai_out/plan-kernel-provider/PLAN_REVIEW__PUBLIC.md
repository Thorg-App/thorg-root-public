# Plan Review: ThorgKernelProvider Implementation

## Executive Summary

The implementation plan is **well-structured and technically sound**, following established patterns in the codebase (DispatcherProvider, AsgardAtomicReference). However, there are a few issues: one missed injection site (ShutdownCleanupListener), a potential DRY violation with existing `NotYetInitializedException`, and a minor constructor signature mismatch for `NonRetryableException`. **Recommend approval with minor revisions.**

---

## Critical Issues (BLOCKERS)

None.

---

## Major Concerns

### 1. Missing Controller: ShutdownCleanupListener

- **Issue**: Plan lists 16 controllers/classes to update, but search reveals 17 usages of `thorgKernel: ThorgKernel`:
  - All 16 listed in plan PLUS `ShutdownCleanupListener` at `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/shutdown/ShutdownCleanupListener.kt`
- **Impact**: If missed, this class will fail to compile after changes are made (assuming `ThorgKernel` bean is removed or changed)
- **Recommendation**: Add `ShutdownCleanupListener` to the controller update list in Phase 4, or document why it should remain unchanged (perhaps it should keep direct kernel injection for shutdown purposes)

### 2. Potential DRY Violation: Existing NotYetInitializedException

- **Issue**: Plan creates new `KernelNotReadyException`, but `NotYetInitializedException` already exists at `thorgCore/src/jvmMain/kotlin/com/thorg/core/exception/NotYetInitializedException.kt`
- **Why**: Creating a new exception when one semantically similar exists may violate DRY
- **Current NotYetInitializedException**:
  ```kotlin
  class NotYetInitializedException(
    messageWithValues: MessageWithValues,
  ) : AsgardBaseException(messageWithValues)
  ```
- **Considerations**:
  - `NotYetInitializedException` extends `AsgardBaseException` (not `NonRetryableException`)
  - A new `KernelNotReadyException` extending `NonRetryableException` may be appropriate if we want to signal "don't retry" semantics
  - However, this should be an explicit decision, not an oversight
- **Suggestion**: Either:
  1. Reuse `NotYetInitializedException` with a specific message (simpler, DRY), OR
  2. Document WHY a new exception is needed (non-retryable semantics, specific handling)

  Leaning toward (1) unless non-retryable semantics are required for client behavior.

---

## Minor Suggestions

### 1. NonRetryableException Constructor Signature

- **Issue**: Plan shows `KernelNotReadyException : NonRetryableException("message")`, but actual `NonRetryableException` requires:
  ```kotlin
  constructor(message: String, vararg values: Val)
  ```
- **Impact**: Minor - just need empty vararg: `NonRetryableException("ThorgKernel is not yet instantiated")`
- **Suggestion**: Update plan code snippet if keeping `NonRetryableException` base class

### 2. Interface Location Consideration

- **Current Plan**: `ThorgKernelProvider` in `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/`
- **Alternative**: Consider placing in `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/` if future multi-platform support is anticipated
- **Assessment**: JVM-only placement is correct for now since `ThorgKernel` itself is JVM-only. No change needed.

### 3. Test Coverage for "Kernel Set After Provider Creation"

- **Current Tests**: Cover provider created without kernel, and provider with kernel set
- **Suggestion**: Add test verifying thread-safety - multiple threads calling `getKernel()` and `isKernelReady()` while another thread calls `setKernel()`. Given `AsgardAtomicReference` usage, this should pass, but explicit testing validates the design.

### 4. ShutdownCleanupListener Decision

- **Question**: Should `ShutdownCleanupListener` use `ThorgKernelProvider` or continue using direct `ThorgKernel` injection?
- **Consideration**: During shutdown, kernel should always be available (was created at startup). Provider adds indirection without benefit here.
- **Suggestion**: Document explicit decision in plan - either update it or exclude it with rationale.

### 5. Existing Bean Injection Compatibility

- **Question**: After changes, will `ThorgKernel` still be available as a bean for direct injection?
- **Current State**: `ServerThorgKernelFactory.getThorgKernel()` returns `ThorgKernel` as `@Singleton`
- **Plan**: Keeps this bean, just adds provider
- **Assessment**: Good - backward compatible. Classes not yet migrated can still inject `ThorgKernel` directly during phased rollout.

---

## Simplification Opportunities (PARETO)

### 1. Consider: Existing Exception Reuse

- **Current**: Create `KernelNotReadyException` extending `NonRetryableException`
- **Simpler**: Reuse `NotYetInitializedException("KernelNotReady", Val("kernel", ValType.STRING))`
- **Value**: One less exception class, follows existing pattern
- **Trade-off**: Loses explicit "non-retryable" parent class (may not matter for client behavior)

### 2. Consider: Batch Controller Updates

- **Current Plan**: 6 batches of controller updates
- **Simpler**: Single batch with all 17 classes (including `ShutdownCleanupListener`)
- **Value**: Fewer intermediate test runs, all changes atomic
- **Trade-off**: Harder to debug if something breaks; batches provide safer rollback points
- **Assessment**: Keep batches for safety - this is appropriate caution for 17 files

---

## Strengths

1. **Follows Existing Patterns**: `DispatcherProvider` pattern is well-established; `AsgardAtomicReference` for thread-safety is correct choice
2. **Phased Implementation**: 5 phases with intermediate test points reduces risk
3. **Clear Interface Design**: `getKernel()` (throws) + `isKernelReady()` (check) provides both explicit and conditional access patterns
4. **PingController Special Handling**: Correct to return "starting" status (HTTP 200) rather than error - allows health monitoring during startup
5. **Future-Proof**: Design accommodates future lazy initialization without requiring additional interface changes
6. **Preserves Backward Compatibility**: Keeping `ThorgKernel` bean means phased migration is safe
7. **Comprehensive Test Strategy**: Unit tests for provider factory, updated integration tests for PingController

---

## Questions for Clarification (Non-Blocking)

1. **Is `ConcernAnalyzer` two classes?** Search shows two matches in same file (lines 30 and 131). Verify both need updating.
2. **HTTP Status for Non-Ping Endpoints**: When kernel not ready, should non-ping endpoints return HTTP 503 (Service Unavailable) or 500? Current plan implies 500 via exception. Document expected behavior.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **Add `ShutdownCleanupListener`** to the list of classes to update (or explicitly document why it should be excluded)
2. **Decide on exception strategy**: Reuse `NotYetInitializedException` OR document why `KernelNotReadyException` is needed

### Recommended (Non-Blocking) Revisions

1. Fix `NonRetryableException` constructor signature in code snippets
2. Add thread-safety test for provider
3. Verify `ConcernAnalyzer` class count (appears to have nested class)

---

## Verification Commands

```bash
# Verify all ThorgKernel injection sites
rg "private val thorgKernel: ThorgKernel" kotlin-jvm/thorgServer/src/main/kotlin --files-with-matches

# Count total usages
rg "private val thorgKernel: ThorgKernel" kotlin-jvm/thorgServer/src/main/kotlin | wc -l

# Check existing exception
cat thorgCore/src/jvmMain/kotlin/com/thorg/core/exception/NotYetInitializedException.kt
```
