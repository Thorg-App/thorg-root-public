# PLANNER Public Communication

## Summary

The plan has been updated based on the PLAN_REVIEWER's feedback. Most items were ACCEPTED as they improve architecture alignment, reduce complexity (KISS), or eliminate duplication (DRY). One item was REJECTED with rationale.

**Status: READY FOR IMPLEMENTATION**

---

## Review Feedback Evaluation

### CRITICAL-1: Architecture Mismatch (VSCModel Structure)

**Verdict: ACCEPTED**

**Reviewer's Point:** Plan creates flat `VSCInternalAPI` with two methods, but architecture specifies `VSCModel` containing `ThorgMarkdownEditorModel` that owns echo detection for BOTH directions.

**Rationale for Acceptance:** The reviewer is correct. The architecture review explicitly states "ThorgMarkdownEditorModel owns echo detection for BOTH directions" which implies a shared component. The flat interface with separate methods is not wrong functionally, but it misses the architecture's intent of having a shared model that encapsulates echo detection logic.

**Changes Made:**
- Restructured to `VSCInternalAPI.markdownEditor: ThorgMarkdownEditorModel`
- `ThorgMarkdownEditorModel` interface with `handleChangeFromNativeEditor()` and `handleChangeFromWebview()`
- Both methods use the SAME echo cache (shared component)
- Added `VSCInternalAPIImpl` as thin container, `ThorgMarkdownEditorModelImpl` as the real implementation

---

### CRITICAL-2: Method Naming Confusion

**Verdict: ACCEPTED**

**Reviewer's Point:** `recordAndCheckIfEcho()` returns `true` for echoes which is confusing. The name suggests checking if something is an echo, but the return value semantics are unclear.

**Rationale for Acceptance:** Valid cognitive load concern. The method should communicate "what to do" not "what it is."

**Changes Made:**
- Renamed to `recordAndShouldProcess(filePath, contentHash): Boolean`
- Returns `true` = SHOULD process (not an echo)
- Returns `false` = should DROP (it's an echo)
- Added clear KDoc explaining the semantics

---

### MAJOR-1: Missing Staleness Check

**Verdict: PARTIALLY ACCEPTED (DEFERRED WITH RATIONALE)**

**Reviewer's Point:** Architecture mentions "timestamp-based staleness check" but plan only covers echo detection.

**Rationale for Deferral:** For local IPC over localhost:
- Network latency is ~1ms (out-of-order delivery extremely rare)
- Echo detection provides sufficient protection against loops
- Staleness check adds complexity with minimal value in this context
- PARETO principle: 80% value (echo detection) at 50% complexity

**Changes Made:**
- Added Section 6.1 "Deferred Items" explicitly documenting staleness check
- Provided V2 implementation path if needed
- Documented the PARETO-based rationale for deferral

---

### MAJOR-2: DRY Violation (Two Controllers)

**Verdict: ACCEPTED**

**Reviewer's Point:** Two near-identical controllers (`NativeEditorChangeController`, `WebviewEditorChangeController`) violates DRY.

**Rationale for Acceptance:** Valid. The only difference is origin. A single controller with two endpoints and shared logic is cleaner.

**Changes Made:**
- Single `MarkdownEditorChangeController` with:
  - `handleChangeFromNative()` endpoint
  - `handleChangeFromWebview()` endpoint
  - Private `handleChange(request, origin)` shared logic
- Reduced file count from 2 to 1
- Eliminated code duplication

---

### MAJOR-3: Missing Event Emission Mechanism

**Verdict: ACCEPTED**

**Reviewer's Point:** Plan doesn't explain how `VSCInternalAPIImpl` emits events that SSE translators receive.

**Rationale for Acceptance:** Valid gap. The event emission path is critical for the feature to work.

**Changes Made:**
- Added explicit event emission code snippet in Phase 3
- Documented that `ThorgMarkdownEditorModelImpl` calls `eventSystem.emit(MarkdownContentChangedEvent(...))`
- SSE translator registration documented in Phase 6

---

### MINOR-1: Typo Perpetuation (`itnernalApi`)

**Verdict: REJECTED**

**Reviewer's Point:** Plan perpetuates the typo. Good opportunity to fix it.

**Rationale for Rejection:**
- Changing directory names during feature work increases diff noise
- Typo fix is orthogonal to this feature
- Introduces risk of breaking imports across multiple files
- Should be a separate, focused refactoring task

**Action:** Will create a follow-up task for typo fix after this feature lands.

---

### MINOR-2: Origin Field in Event Definition

**Verdict: ACCEPTED**

**Changes Made:**
- Added `val origin: MarkdownChangeOrigin` to `MarkdownContentChangedEvent` data class definition in Phase 4.

---

### MINOR-3: Content Hash Algorithm

**Verdict: ACCEPTED**

**Changes Made:**
- Explicitly documented "MD5" in Section 1.2 and Phase 2
- Added note: "fast, sufficient for echo detection - no cryptographic requirements"

---

### MINOR-4: Serialization Annotations

**Verdict: ACCEPTED**

**Changes Made:**
- Added explicit note in Phase 1 that `@Serializable` annotation is required for:
  - `MarkdownEditorChange`
  - `MarkdownContentChangedSseEvent`

---

### SIMP-1: Single Controller

**Verdict: ACCEPTED** (Same as MAJOR-2, addressed there)

---

### SIMP-2: Defer Frontmatter

**Verdict: PARTIALLY ACCEPTED**

**Rationale:** Frontmatter is included in V1 as pass-through (no server-side modification). V2 enhancements documented in Section 6.2.

---

### Additional Suggestions (Duration wrapper, defensive logging)

**Verdict: ACCEPTED**

**Changes Made:**
- `MarkdownEchoDuration` now wraps `kotlin.time.Duration` (idiomatic Kotlin)
- Added acceptance criterion for "Defensive logging on rapid updates from same source (potential loop indicator)"

---

## Summary of Changes to Plan

1. **Structure:** VSCInternalAPI now contains `ThorgMarkdownEditorModel` (matches architecture)
2. **Naming:** `recordAndShouldProcess()` instead of `recordAndCheckIfEcho()`
3. **DRY:** Single controller with two endpoints
4. **Event Emission:** Explicit code showing how events flow to SSE translators
5. **Origin Field:** Added to `MarkdownContentChangedEvent`
6. **Serialization:** `@Serializable` annotations documented
7. **MD5:** Explicitly documented as hash algorithm
8. **Duration:** Uses idiomatic `kotlin.time.Duration` wrapper
9. **Staleness:** Deferred to V2 with PARETO rationale
10. **Defensive Logging:** Added as acceptance criterion

---

## Plan Location

**Updated Plan:** `.ai_out/wysiwyg-sync/sync-state-impl/detailed_plan.md`

---

## Next Steps

The plan is now ready for implementation. All CRITICAL and MAJOR concerns have been addressed. The one REJECTED item (typo fix) is intentionally deferred as a separate refactoring task.

**READY FOR IMPLEMENTATION HANDOFF**
