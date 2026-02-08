# Plan Review: Staged Result Refactor

## Executive Summary

The plan is well-structured and correctly identifies most files requiring modification. However, there are **two critical integration gaps** that would cause compile errors: (1) `NoteShallowParserL3VaultAware.shallowParseForEventsUnordered` expects `List<FileNotificationEvent>` but `StagedEntry` is not directly compatible, and (2) `FileChangeEventShallowParser.toAbsentNotifications()` extension function needs updating. The type modeling is sound, but the consumer update sections need more detail on extracting `FileNotificationEvent` from `StagedEntry`.

---

## Critical Issues (BLOCKERS)

### 1. Missing Consumer Update: `FileChangeEventShallowParser.shallowParse()`

**Issue:** The plan mentions updating field access but does not address that `NoteShallowParserL3VaultAware.shallowParseForEventsUnordered()` takes `List<FileNotificationEvent>`, not `List<StagedEntry>`.

**Current Code** (`FileChangeEventShallowParser.kt:23`):
```kotlin
val shallowParsed: List<ShallowParsedResult<FileNotificationEvent>> =
  noteShallowParserL3VaultAware.shallowParseForEventsUnordered(result.addedOrModified)
```

**Impact:** When `result.toIndex` becomes `List<StagedEntry>`, this will not compile. The plan must specify how to extract events.

**Recommendation:** Add explicit step:
```kotlin
val shallowParsed: List<ShallowParsedResult<FileNotificationEvent>> =
  noteShallowParserL3VaultAware.shallowParseForEventsUnordered(
    result.toIndex.map { it.requireFileNotificationEvent() }
  )
```

### 2. Missing Consumer Update: `toAbsentNotifications()` Extension Function

**Issue:** The plan does not mention the `List<FileNotificationEvent>.toAbsentNotifications()` private extension function in `FileChangeEventShallowParser.kt`.

**Current Code** (`FileChangeEventShallowParser.kt:45`):
```kotlin
private fun filterToDeleted(...): List<ShallowParsedFileAbsentNotification> =
  deleted.toAbsentNotifications() + ...
```

Where `deleted` is currently `List<FileNotificationEvent>` but will become `List<StagedEntry>`.

**Impact:** Compile error - extension function signature mismatch.

**Recommendation:** Either:
1. Change the call to `result.toDeindex.map { it.requireFileNotificationEvent() }.toAbsentNotifications()`, OR
2. Create new extension: `List<StagedEntry>.toAbsentNotificationsFromStagedEntries()`

---

## Major Concerns

### 1. `FileChangeEventProcessorL1.sendEventThatWeIgnored()` Needs More Detail

**Concern:** The plan states "Update field access" but the code creates `FileNotificationProcessedEvent(processed = it, ...)` where `it` is currently a `FileNotificationEvent` from `result.all()`.

**Current Code** (`FileChangeEventProcessorL1.kt:31-36`):
```kotlin
val toSendEvents =
  toIgnoreDueToBeingOutOfVault.all().map {
    FileNotificationProcessedEvent(
      processed = it,  // <-- 'it' is FileNotificationEvent
      processingType = ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT,
    )
  }
```

**After Change:** `all()` returns `List<StagedEntry>`, so `it` would be `StagedEntry`.

**Suggestion:** Plan should explicitly show:
```kotlin
toIgnoreDueToBeingOutOfVault.all().map { stagedEntry ->
  FileNotificationProcessedEvent(
    processed = stagedEntry.requireFileNotificationEvent(),
    processingType = ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT,
  )
}
```

### 2. `IndexIntentReason` May Be Premature (YAGNI)

**Concern:** The plan introduces `IndexIntentReason` enum with `VAULT_REGISTERED` and `VAULT_DEREGISTERED` values for a feature that is explicitly out of scope. This is speculative design that could change when the actual feature is implemented.

**Suggestion:** Consider deferring `IndexIntentReason` to the follow-up PR when vault registration is actually implemented. For this PR, `FromIndexIntent` could simply have `val reason: String` as a placeholder, or the entire `FromIndexIntent` variant could be omitted (only introducing `FromFileWatcher`).

---

## Simplification Opportunities (PARETO)

### 1. Consider Whether `StagedEntry` Wrapper is Necessary

**Current Plan:** Introduces `StagedEntry` as a wrapper around `StagedEntrySource`.

**Simpler Alternative:** Use `StagedEntrySource` directly as the list element type. The accessor methods on `StagedEntry` (`filePath`, `sequenceNum`, `intent`) are just delegations to `source`.

**Value:** One less class to maintain. The convenience methods `fileNotificationEventOrNull()` and `requireFileNotificationEvent()` could be extension functions on `StagedEntrySource` instead.

**Counter-argument:** If future extensions to `StagedEntry` are anticipated beyond what `StagedEntrySource` provides, the wrapper is justified. Otherwise, reconsider.

### 2. `StagedResult.all()` Return Type Decision

**Current Plan:** `all()` returns `List<StagedEntry>`.

**Note:** This is correct and aligns with the design. Just flagging that consumers like `FileChangeEventProcessorL1.sendEventThatWeIgnored` rely on this and need careful updating.

---

## Minor Suggestions

1. **Test Coverage:** The plan mentions updating assertions but should also add tests that verify `intent` values are correctly computed from `FileWatcherEventType`. For example:
   - `FileWatcherEventType.FileCreated` -> `IndexIntent.TO_INDEX`
   - `FileWatcherEventType.FileDeleted` -> `IndexIntent.TO_DEINDEX`

2. **KDoc for New Types:** The plan shows good documentation. Ensure `StagedEntry.requireFileNotificationEvent()` documents when it throws and why (for cases when source is `FromIndexIntent`).

3. **Package Organization:** All new types are in `.data` package - this is correct and consistent.

4. **Consider Extension Function for Event Extraction:** In `StagedEntry` or as top-level:
   ```kotlin
   fun List<StagedEntry>.extractFileNotificationEvents(): List<FileNotificationEvent> =
     map { it.requireFileNotificationEvent() }
   ```
   This could reduce boilerplate across multiple consumers.

---

## Strengths

1. **Clear Goal and Rationale:** The plan clearly explains the "why" - preparing for future index intent operations without implementing them.

2. **Proper Sealed Interface Usage:** Using `sealed interface StagedEntrySource` enables exhaustive `when` expressions and compile-time safety when new source types are added.

3. **Out of Scope Clearly Defined:** Explicitly stating what is NOT changing (e.g., `ShallowParsedFileChangeEvents.deleted`) prevents scope creep.

4. **Verification Steps Included:** The plan includes build and test commands for verification.

5. **Preserves Existing Behavior:** The design maintains backwards compatibility for file watcher events while enabling future extensibility.

6. **`BackgroundFileChangeProcessorCoroutine` Correctly Identified as No-Change:** Verified - it only uses `result.size()` which works with the new design.

7. **Correct Understanding of `eventSequenceNum`:** The plan correctly identifies that `eventSequenceNum` comes from the `Event` base class, which `FileNotificationEvent` extends.

---

## Files Verification Summary

| File (Plan) | Status | Notes |
|-------------|--------|-------|
| `StagedResult.kt` | Correct | Field rename correct |
| `IndexIntent.kt` (NEW) | Correct | Simple enum, well-designed |
| `StagedEntrySource.kt` (NEW) | Mostly Correct | Consider deferring `IndexIntentReason` |
| `StagedEntry.kt` (NEW) | Correct | Consider if wrapper necessary |
| `FileChangeStagingArea.kt` | Correct | Storage type change identified |
| `ProcessingDecider.kt` | Correct | Uses `filePath` accessor |
| `FileChangeEventShallowParser.kt` | **INCOMPLETE** | Missing `toAbsentNotifications()` and event extraction |
| `FileChangeEventProcessorL0.kt` | Correct | Parameter naming only |
| `FileChangeEventProcessorL1.kt` | **NEEDS DETAIL** | `sendEventThatWeIgnored` extraction not shown |
| `BackgroundFileChangeProcessorCoroutine.kt` | Correct | No changes needed |
| `FileChangeStagingAreaTest.kt` | Correct | Assertion updates identified |

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale:** The plan is architecturally sound and well-thought-out. The critical issues identified are **detail gaps** rather than fundamental design flaws. Once the two blocking issues (1. event extraction in `FileChangeEventShallowParser.shallowParse()`, 2. `toAbsentNotifications()` extension function) are addressed with explicit code examples, this plan is ready for implementation.

**Recommended Action:** Update the plan to include explicit code snippets for:
1. `FileChangeEventShallowParser.shallowParse()` - showing `map { it.requireFileNotificationEvent() }` pattern
2. `FileChangeEventShallowParser.filterToDeleted()` - showing how `toAbsentNotifications()` is called
3. `FileChangeEventProcessorL1.sendEventThatWeIgnored()` - showing event extraction

Once these three locations have explicit code, the plan can be implemented safely.
