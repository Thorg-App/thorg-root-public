# Plan Review

## Executive Summary

The plan is well-structured and follows existing codebase patterns. However, there are several DRY violations and some missed architecture details that need attention. The plan deviates from the approved architecture by NOT including the `VSCModel` container structure and misses the distinction between echo cache and staleness timestamp tracking. Overall, the implementation approach is sound but needs refinement before implementation.

## Critical Issues (BLOCKERS)

### CRITICAL-1: Missing VSCModel Container Structure

**Issue:** The architecture specifies `VSCModel` as a container within `KernelInternalAPI` containing `nativeVSCModel` and `thorgMainWebviewModel`. The plan instead creates `VSCInternalAPI` as a flat interface with two methods.

**Impact:** Diverges from the approved architecture pattern. The architecture explicitly states "ThorgMarkdownEditorModel owns echo detection for BOTH directions" - this suggests a shared component, not two separate method paths.

**Recommendation:** Restructure to match architecture:
```kotlin
interface VSCInternalAPI {
    val markdownEditor: ThorgMarkdownEditorModel  // Shared echo detection
}

interface ThorgMarkdownEditorModel {
    suspend fun handleChangeFromNativeEditor(...)
    suspend fun handleChangeFromWebview(...)
}
```

### CRITICAL-2: Echo Cache Semantics Inverted

**Issue:** The plan's `recordAndCheckIfEcho` returns `true` if it's an echo, but the name suggests "record and check if echo" - the name and semantics are confusing.

**Impact:** Cognitive load on implementers. The name doesn't follow the principle of least surprise.

**Recommendation:** Rename to either:
- `isEchoAndRecord(...)`: Boolean (true = is echo, skip processing)
- OR `recordAndShouldProcess(...)`: Boolean (true = should process, not an echo)

The second option is clearer as it returns "what to do" rather than "what it is".

---

## Major Concerns

### MAJOR-1: Missing Staleness Check Mechanism

**Concern:** The architecture mentions "Shared cache for echo detection AND timestamp-based staleness check". The plan only addresses echo detection, not staleness.

**Why:** The architecture explicitly calls out timestamp-based staleness as a separate concern. If a slow network causes an old update to arrive after a newer one, the staleness check should reject it.

**Suggestion:** Add a staleness mechanism either:
1. Store `(filePath, lastTimestamp)` separately and reject if `request.timestamp < lastTimestamp`
2. Or document this as intentionally deferred to V2 with explicit reasoning

### MAJOR-2: DRY Violation - Two Separate Controllers

**Concern:** `NativeEditorChangeController` and `WebviewEditorChangeController` will be nearly identical. Only the origin differs.

**Why:** Violates DRY. Both do: receive request -> convert to internal -> call API -> return response.

**Suggestion:** Single controller with two endpoints, or better, use the origin as a path parameter:
```kotlin
@Controller("/vsc/api/per-view")
class MarkdownEditorChangeController {
    @Post("/{origin}/change")  // origin = "thorg-ext-host" or "thorg-main-webview"
    suspend fun handleChange(origin: String, request: MarkdownEditorChangeRequest)
}
```

### MAJOR-3: Missing Event Emission Mechanism

**Concern:** Phase 3's `VSCInternalAPIImpl` is supposed to emit `MarkdownContentChangedEvent` after file write, but the plan doesn't show how events are emitted or how SSE translators receive them.

**Why:** This is the critical path for SSE broadcast. Without this, the SSE events won't be triggered.

**Suggestion:** Explicitly document:
1. How `VSCInternalAPIImpl` emits the event (likely via `EventSystem.emit()` or similar)
2. How `MarkdownContentChangedSseTranslator` is registered to receive these events

---

## Minor Concerns

### MINOR-1: Typo Perpetuation

The plan correctly notes the typo `itnernalApi` should be `internalApi` but perpetuates it. While consistency with existing code is good, this is a good opportunity to fix it.

**Suggestion:** If scope allows, fix the typo during this work or create a follow-up task.

### MINOR-2: Phase 4 - Missing Origin Field in Internal Event

`MarkdownContentChangedEvent` needs an `origin` field but it's only mentioned in the routing logic, not in the event definition.

**Suggestion:** Explicitly add `val origin: MarkdownChangeOrigin` to the event class definition in Phase 4.

### MINOR-3: Content Hash Algorithm Not Specified

The plan mentions "content hash" but doesn't specify the algorithm. The planner's private notes say "MD5" but this isn't in the plan.

**Suggestion:** Add explicit note: "Use MD5 for content hashing (sufficient for echo detection, no cryptographic requirements)."

### MINOR-4: Missing Wire Format Serialization Details

`MarkdownEditorChange` is in `thorgCoreShared/commonMain` but serialization annotation (`@Serializable`) isn't mentioned.

**Suggestion:** Specify that Kotlin Serialization annotations are needed for cross-platform compatibility.

---

## Simplification Opportunities (PARETO)

### SIMP-1: Single Controller Instead of Two

**Current:** Two near-identical controllers (`NativeEditorChangeController`, `WebviewEditorChangeController`)

**Simpler alternative:** One `MarkdownEditorChangeController` with two endpoints that share request handling logic.

**Value:** Less code, easier maintenance, reduced DRY violation.

### SIMP-2: Defer Frontmatter Support

**Current:** Plan includes `frontmatterJson: String?` throughout the data structures.

**Simpler alternative:** Based on the architecture review (OQ-13), frontmatter support could be deferred to V2.

**Value:** Simpler V1 implementation. The architecture review explicitly recommends this as "80% of the value at roughly 50% of the implementation cost."

**Note:** This may already be intended but isn't explicitly stated as "deferred" in the plan.

---

## Minor Suggestions

1. **Test naming:** Follow the existing pattern `MarkdownEchoCacheImplTest` should use the module's test naming convention (check if it's `XxxTest` or `XxxSpec`).

2. **Consider making `MarkdownEchoDuration` a `kotlin.time.Duration` wrapper** instead of raw `Long` millis - more idiomatic Kotlin.

3. **Add defensive logging** as recommended in the architecture review - log a warning if suspiciously rapid updates are detected from the same source (potential infinite loop indicator).

4. **Path validation** should explicitly mention canonical path resolution (resolves symlinks) as noted in the architecture review.

---

## Strengths

1. **Well-organized phases** - Dependencies between phases are clearly documented, and parallelization opportunities are identified (Phases 4 and 5 after Phase 3).

2. **Follows existing patterns** - The controller pattern matches `ControllerNewNote.kt` with `withRequestContext(out)` wrapper.

3. **Complete file inventory** - Both new files and modified files are explicitly listed with clear purposes.

4. **Leverages existing infrastructure** - Uses `NoteMutator` for file writes and the established SSE translator pattern (`SseEventTranslator<E>`).

5. **Testing strategy is comprehensive** - Unit tests for each component, integration tests for end-to-end flow, and specific scenario tests for echo prevention.

6. **Risk assessment is thorough** - Identifies race conditions, path traversal, and content hash collision as risks with appropriate mitigations.

7. **Caffeine version selection is appropriate** - 3.1.8 is stable and widely used in the Java ecosystem.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Changes Before Implementation

1. **CRITICAL-1:** Restructure `VSCInternalAPI` to match the architecture's `VSCModel` with `ThorgMarkdownEditorModel` pattern.
2. **CRITICAL-2:** Rename `recordAndCheckIfEcho` to clarify semantics.
3. **MAJOR-1:** Address staleness check - either implement or explicitly document as deferred.
4. **MAJOR-2:** Consider consolidating to a single controller (or justify the separation).
5. **MAJOR-3:** Document the event emission mechanism explicitly.

### Recommended Changes (Not Blocking)

- Add serialization annotations to wire format classes
- Specify MD5 as the hashing algorithm
- Add origin field to `MarkdownContentChangedEvent` definition
- Consider deferring frontmatter to V2 explicitly

---

## Files Referenced in This Review

| File | Purpose |
|------|---------|
| `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/KernelInternalAPI.kt` | Existing internal API pattern |
| `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNote.kt` | Controller pattern reference |
| `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/FocusedNoteChangedSseTranslator.kt` | SSE translator pattern |
| `/usr/local/workplace/mirror/thorg-root-mirror-2/.ai_out/WYSIWYG-editor-server-modeling/master/ARCHITECTURE_REVIEWER__PUBLIC.md` | Architecture review approval |
| `/usr/local/workplace/mirror/thorg-root-mirror-2/.ai_out/wysiwyg-server-modeling/plan-markdown-editor/ARCHITECTURE_REVIEWER__PUBLIC.md` | Detailed architecture feedback |
