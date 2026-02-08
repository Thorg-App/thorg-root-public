# Plan Reviewer Private Context: doc-val-lenient-read

## Review Iteration: 2 (Final)
## Date: 2026-01-19
## Status: APPROVED

## Key Files Reviewed

1. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/doc/ai_comm/doc-val-lenient-read/plan.md`
2. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/.ai_out/doc-val-lenient-read/PLANNER__PUBLIC.md`
3. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt`
4. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/config/docVal/DocValUtil.kt`
5. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJsonTest.kt`

## Analysis Notes

### Current Code Structure

`WorkspaceConfigJson` has:
- `validateRootDoc(obj)` - validates `_top_level__thorg_doc_do_not_edit` exists and is string
- `extractVaults(obj)` - uses `DocValUtil.extract<T>()` which requires both value AND doc field

`DocValUtil.extract<T>()` throws if:
- fieldName missing
- fieldName__thorg_doc_do_not_edit missing
- type mismatch

### Why I Rejected Adding to DocValUtil

1. **SRP Violation:** `DocValUtil` is for the DocVal pattern. A method that extracts values WITHOUT docs contradicts the class's purpose.

2. **YAGNI:** The plan justifies `extractValueOnly()` with "reusability" but there's no current need elsewhere. Speculative generalization.

3. **Simpler Alternative Exists:** The extraction logic is ~5 lines. Inlining it in `WorkspaceConfigJson` is cleaner than creating a new utility method.

4. **Module Boundary:** `DocValUtil` is in `asgardCore` (shared utilities). This change would pollute the shared module for a thorg-specific need.

### Test Coverage Analysis

Existing tests that need modification:
- Line 80-104: "should throw exception when top-level doc field is missing" - flip to success
- Line 129-153: "should throw exception when vaults doc field is missing" - flip to success

Test that stays the same:
- Line 106-127: "should throw exception when vaults field is missing" - still fails (data field)

### Implementation Simplicity Estimate

**Proposed approach (inline in WorkspaceConfigJson):**
- ~15 lines changed in `WorkspaceConfigJson.kt`
- ~25 lines changed in tests
- 0 lines changed in `DocValUtil.kt`

**Original plan approach:**
- ~15 lines changed in `WorkspaceConfigJson.kt`
- ~25 lines changed in tests
- ~10 lines added in `DocValUtil.kt`

The inline approach is simpler and has smaller scope.

## Feedback Resolution Tracking

| Iteration | Feedback | Status | Notes |
|-----------|----------|--------|-------|
| 1 | Do NOT add `extractValueOnly()` to DocValUtil | ACCEPTED | Plan revised to keep extraction inline |
| 1 | Delete `validateRootDoc()` entirely | ACCEPTED | Explicit deletion step added |
| 1 | Clarify return type change | ACCEPTED | Signature change documented with before/after |

## Final Assessment

The plan is well-constructed and ready for implementation. Key positives:
- Focused scope (2 files only)
- No pollution of shared modules
- Clear test strategy
- Low risk (additive change)

## Things to Watch During Implementation

1. Proper handling of `@Suppress("UNCHECKED_CAST")` annotation
2. Error messages still being descriptive with bracket notation for values
3. Exception type consistency (should still throw `WorkspaceConfigException` not `IllegalArgumentException`)
4. Round-trip test should verify docs are regenerated on write
