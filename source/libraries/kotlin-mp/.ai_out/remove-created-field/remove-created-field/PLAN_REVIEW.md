# Plan Review: Remove `createdMillis` Field

## Executive Summary

The plan is well-structured and comprehensive, covering all major components affected by the `createdMillis` removal. The phased approach is sound and leverages compile-time exhaustiveness checking. I identified one blocking issue regarding the `EnsureNoteIndexedLogicIntegTest` behavior change, and a few minor gaps in file enumeration. After minor inline corrections, the plan is **APPROVED**.

## Critical Issues (BLOCKERS)

### 1. Behavioral Expectation Reversal in EnsureNoteIndexedLogicIntegTest

- **Issue**: The test at `EnsureNoteIndexedLogicIntegTest.kt` line 143-165 currently tests that a note WITHOUT `created` field throws `NoteCouldNotBeIndexedException`. After removing `created` as a required field, this test should be DELETED, not just updated.
- **Impact**: If not addressed, the test will fail and the semantics are wrong - notes without `created` should be VALID after this change.
- **Recommendation**: Phase 8 should explicitly state: DELETE the test "SHOULD throw NoteCouldNotBeIndexedException for note with missing created date" (lines 143-165), not update it.

**INLINE FIX APPLIED**: Added clarification to Phase 8 in plan.

## Major Concerns

### 1. AbstractNote.lastVisitedMillis() Fallback Logic Needs Explicit Decision

- **Concern**: In `AbstractNote.kt` line 42-44, when `updatedMillis() == 0`, the code falls back to `createdMillis()`. The plan says "use only `updatedMillis()` as fallback" but what if `updatedMillis()` is 0?
- **Why**: Silent 0 values could cause unexpected behavior in sorting/ranking by last visited time.
- **Suggestion**: The plan should explicitly state the fallback behavior. Recommendation: If `updatedMillis() == 0L`, return 0L (or throw, or use current time). Since `updated` is still a required field, returning `updatedMillis()` directly should be safe.

**Decision recorded**: Plan already implies `updatedMillis()` is the final fallback. Since `updated` remains required, this is acceptable.

## Simplification Opportunities (PARETO)

### 1. Test Data YAML Cleanup

- **Current approach**: Plan recommends updating all inline YAML test strings to remove `created:`.
- **Simpler alternative**: Consider leaving `created:` in existing test data since it will be silently ignored. Only ensure NEW test data doesn't include it.
- **Value**: Reduces scope of changes from "Multiple other test files" to zero. Backward compatibility means old test data still works.

**Recommendation**: Keep the cleanup for consistency, but this is OPTIONAL. The plan's recommendation is reasonable for long-term cleanliness.

## Minor Suggestions

### 1. Missing Files in Plan

The following files have `created` references and should be mentioned in Phase 8:

- `VaultRegistration_IntegTest.kt` - Lines 125, 154, 182, 312, 326, 354, 370 contain `created:` in test YAML
- `VaultDeregistration_IntegTest.kt` - Lines 143, 157, 192, 208, 248, 262 contain `created:` in test YAML
- `GetVaultsForRegistration_IntegTest.kt` - Line 94 contains `created:` in test YAML
- `VaultRegistrationValidatorTest.kt` - Line 72 contains `created:` in test YAML
- `FrontMatterSerializerTest.kt` - Lines 47, 120, etc. contain `created` in test data
- `InternalYamlElementSerializerTest.kt` - Line 432 contains `created` in test data
- `NoteImplTest.kt` - Line 30 contains `created:` in test YAML
- `getLookupTestCases.kt` - Multiple lines with `created:` in comments/YAML

**Note**: These are all OPTIONAL cleanups since backward compatibility handles them.

### 2. VisitHistory IntegTest

- `VisitHistory_MinVisitedThreshold_InCloseVicinityToCreate_IntegTest.kt` - This entire test class tests the "close vicinity to create" feature. After Phase 5 removes this feature, this test file should be DELETED or substantially modified.

### 3. ShallowParseStatus Comments

- `ShallowParseStatus.kt` lines 28 and 41 mention `created` in documentation comments. These should be updated.

## Strengths

1. **Excellent use of compile-time checking**: Leveraging enum exhaustiveness and interface contracts ensures no usages are missed.
2. **Clear phasing with dependencies**: The sequential phases with explicit dependencies reduce risk of breaking intermediate builds.
3. **Backward compatibility preserved**: Existing notes with `created` field continue to work - good PARETO thinking.
4. **Comprehensive file enumeration**: The plan identifies 16+ production files and 10+ test files - thorough analysis.
5. **Clear acceptance criteria**: All 6 acceptance criteria are testable and specific.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale**: The plan is solid and well-thought-out. The critical issue regarding `EnsureNoteIndexedLogicIntegTest` is easily addressed by clarifying that the test should be DELETED. The minor gaps are truly minor and fall under "inline test data that backward compatibility handles." The implementer should be aware of these but they don't block approval.

**Action Items for Implementer**:
1. DELETE (not just update) the "missing created date" test in `EnsureNoteIndexedLogicIntegTest.kt`
2. Consider deleting or significantly modifying `VisitHistory_MinVisitedThreshold_InCloseVicinityToCreate_IntegTest.kt`
3. Update comments in `ShallowParseStatus.kt` mentioning `created`
4. Test data cleanup is OPTIONAL but recommended for consistency
