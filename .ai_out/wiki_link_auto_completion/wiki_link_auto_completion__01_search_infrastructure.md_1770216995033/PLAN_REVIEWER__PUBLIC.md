# Plan Review: Phase 01 - Search Infrastructure (Iteration 2)

## Executive Summary

The revised plan successfully addresses all major concerns from Iteration 1. The PLANNER has properly incorporated feedback regarding Tier 2 using `search()`, simplified query data structures from sealed class to ordered list, and made empty query behavior explicit. The rejections regarding `NoteNameLookupRequest` are **well-reasoned** - code verification confirms `WildcardLookupRequest` has a mandatory UI dependency that would violate architectural constraints.

**Recommendation:** APPROVED - the plan is ready for implementation.

---

## Assessment of Changes

### Accepted Feedback - All Properly Addressed

| Feedback Item | Assessment |
|---------------|------------|
| **Tier 2 should use `search()` not `lookup()`** | PROPERLY ADDRESSED. Section 2 and Phase 3.6 now clearly show `executeFullSearch()` using `searchIndex.search()` for Tier 2, which searches multiple fields including CONTENT. |
| **Empty query behavior is defined** | PROPERLY ADDRESSED. Moved from Open Questions to explicit handling in Phase 3.6 step 4a with code snippet showing early return of recently visited notes. |
| **Simplify query priority data structures** | PROPERLY ADDRESSED. The sealed class hierarchy is replaced with simple `QueryConfig` data class and `QueryTier`/`FilterType` enums. List order = priority. Clean and KISS-compliant. |
| **Eliminate `LOOKUP_NOTE_NAME_ONLY` MatchType** | PROPERLY ADDRESSED. Phase 3.3 now explicitly states "use existing `MatchType.LOOKUP_WILDCARD` (reuse, don't create new enum)". |
| **Add negative test cases** | PROPERLY ADDRESSED. Section 5 now includes test cases 5 and 6 for "all queries fail" and "some queries timeout" scenarios. |
| **Use 5s timeout instead of 10s** | PROPERLY ADDRESSED. Phase 3.6 and Section 4 now specify 5 second timeout. |

---

## Evaluation of Rejection Rationale

### Rejection 1: Keep `NoteNameLookupRequest` separate from `WildcardLookupRequest`

**PLANNER's Rationale:**
> `WildcardLookupRequest` requires `originalLookupRequest: LookupRequestUI` which couples it to the UI layer.

**My Verification:**
I reviewed `WildcardLookupRequest.kt` (line 10):
```kotlin
val originalLookupRequest: LookupRequestUI,  // Non-nullable, required parameter
```

**Assessment: VALID REJECTION**

The `LookupRequestUI` import creates a direct dependency on UI-layer types. Since `AutoCompletionSearcher` lives in `thorgCore` and "thorgCore must not include UI or server dependencies" (per CLAUDE.md), using `WildcardLookupRequest` would violate this architectural constraint.

The PLANNER's approach of creating a simpler `NoteNameLookupRequest` without UI coupling is the correct design for separation of concerns.

### Rejection 2: Keep `lookupNoteNameOnly()` as new method

**PLANNER's Rationale:**
> The spec explicitly requests a new method. Creating a distinct method: (1) provides a clearer API contract, (2) avoids requiring `LookupRequestUI` construction.

**Assessment: VALID REJECTION**

This follows from Rejection 1. If we need `NoteNameLookupRequest` (which we do, per above), then a new method accepting that type is necessary. The alternative of modifying `lookup()` to accept multiple request types would be less clean and potentially break existing callers.

---

## Remaining Minor Observations

### 1. DRY Opportunity in Query Building (Not a Blocker)

Phase 3.2 notes "Can share wildcard building logic with existing `LookupQueryBuilder` - DRY opportunity." This is a good observation. During implementation, consider extracting a shared helper for wildcard pattern creation (`*${string.lowercase()}*`) to avoid duplication.

### 2. Empty Query Test Coverage

Test case 4 ("GIVEN empty query WHEN search('') THEN returns recently visited notes (not empty)") depends on having recently visited notes in the test setup. Ensure the test setup includes notes with recent visit timestamps.

### 3. Special Character Handling (Deferred Appropriately)

Q1 (special character escaping) remains open with a reasonable recommendation (Option A: escape). This is acceptable - the decision can be finalized during implementation without blocking the plan.

---

## Strengths (Carried Forward + New)

1. **Clear Tier 1/Tier 2 Distinction:** The revised plan explicitly shows `lookupNoteNameOnly()` for Tier 1 and `search()` for Tier 2 - no ambiguity.

2. **Code Verification Evidence:** The plan includes actual code snippets from `QueryFactory.kt` proving that `LookupQueryBuilder` uses only `NOTE_NAME_LOWERCASE_FOR_LOOKUP` and `SearchQueryBuilder` uses multiple fields. This builds confidence.

3. **Simplified Data Structures:** The `QueryConfig` / `QueryTier` / `FilterType` approach is much cleaner than a sealed class hierarchy. List order as priority is intuitive and easy to modify.

4. **Explicit Empty Query Handling:** No longer an open question - the implementation path is clear.

5. **Proper Architectural Boundaries:** The decision to create `NoteNameLookupRequest` respects the "thorgCore must not depend on UI" constraint.

6. **Comprehensive Testing Strategy:** Both positive and negative test cases are now covered, including partial failure scenarios.

---

## Verdict

- [x] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Convergence Reached:** The plan adequately addresses all critical and major concerns. The rejections are well-reasoned and supported by code evidence. Minor DRY opportunities can be addressed during implementation.

The plan is ready for the IMPLEMENTER to proceed.

---

## Files Referenced

- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/WildcardLookupRequest.kt` - Verified UI coupling (line 10: `originalLookupRequest: LookupRequestUI`)
- `/usr/local/workplace/mirror/thorg-root-mirror-2/.ai_out/wiki_link_auto_completion/wiki_link_auto_completion__01_search_infrastructure.md_1770216995033/PLANNER__PUBLIC.md` - Revised plan (Iteration 2)
