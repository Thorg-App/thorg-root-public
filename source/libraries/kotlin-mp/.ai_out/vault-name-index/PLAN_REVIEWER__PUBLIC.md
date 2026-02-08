# Plan Review: Add Vault Name to Lucene Search Index

## Review Summary
**NEEDS REVISION** - The plan has solid technical fundamentals and follows existing patterns well, but there is a **critical discrepancy** between the confirmed design decision and the implementation plan that must be resolved before proceeding.

## Critical Issues (BLOCKERS)

### 1. Boost Value Mismatch - MUST RESOLVE
**Issue**: Plan proposes `vaultNameForSearchBoost = 0.8f`, but the confirmed design decision states `0.5f`

**Evidence**:
- Context header states: "Vault name boost weight = **0.5f**"
- Context header states ranking: "note_name (1.6) > title (1.5) > content (1.0) > vault_name (0.5)"
- Plan proposes: "0.8f (half of note name boost 1.6f)"
- Plan includes `#QUESTION_FOR_HUMAN` asking about this decision

**Impact**: This is a fundamental parameter that affects search result ranking. The plan cannot proceed with conflicting values.

**Recommendation**:
- Remove the `#QUESTION_FOR_HUMAN` section from the plan
- Use the confirmed value: `val vaultNameForSearchBoost: Float = 0.5f`
- Update all documentation/comments to reflect 0.5f
- Update test expectations to match 0.5f ranking behavior

---

## Important Feedback

### 1. Test File Structure Needs Refinement
**Concern**: The test file skeleton in PRIVATE notes uses a `setupWorkspace()` helper that creates notes OUTSIDE of describe blocks, which could lead to test interdependencies.

**Why**: Looking at `ExactSearchIntegTest.kt`, notes are created INSIDE individual describe blocks for better isolation. The pattern in PRIVATE notes creates notes once and reuses them across tests, which violates test independence.

**Suggestion**:
```kotlin
describe("GIVEN notes in vault named 'test-vault'") {
  val allVaults = kernel.workspace().vaults.toList()
  val vault1 = allVaults[0]
  val vault2 = allVaults[1]

  val noteInTestVault = kernel.testNoteFactory.createTestNote(
    "note.alpha",
    "some content",
    vault1,
  ).note

  val noteInOtherVault = kernel.testNoteFactory.createTestNote(
    "note.beta",
    "other content",
    vault2,
  ).note

  kernel.awaitZeroOutstandingEventsWithoutDelay()

  it("WHEN searching for vault name term THEN finds notes from that vault") {
    // Assumes vault1.name contains "test" or similar
    val results = kernel.search(SimpleSearchRequestUI("test"))
    results.noteBundle shouldHaveNoteNames listOf(noteInTestVault.noteNameOriginalCase)
  }
}
```

**Alternative**: If vaults don't have controllable names in test setup, test scenarios should be adjusted to search for whatever the actual vault names are, with clear documentation.

### 2. Vault Name Assumptions in Tests
**Concern**: The plan doesn't address how to verify vault names in test assertions, or whether test vault names are controllable.

**Why**: Tests need to know what vault names exist to craft meaningful search queries. The plan assumes we can search for "test" and find vault1, but doesn't verify this assumption.

**Suggestion**: Add a test preamble that documents the vault names:
```kotlin
// Log vault names for test clarity
val vault1Name = vault1.name
val vault2Name = vault2.name
// Then craft searches based on actual names
```

Or better: Verify whether ThorgKernelDescribeSpec allows custom vault creation with specific names.

### 3. Edge Case: Empty/Whitespace-Only Vault Names
**Concern**: Plan mentions "empty vault name should not happen" but doesn't verify this at the code level.

**Why**: Defense in depth - if the assumption is violated, indexing could fail silently.

**Suggestion**: Add a null-safety check or assertion in IndexDocumentFactory:
```kotlin
// Defensive: vault names should never be empty, but handle gracefully
val vaultNameToIndex = note.vault.nameLowercase.takeIf { it.isNotBlank() } ?: ""
doc.add(typicalTextField(IndexDocumentFieldName.VAULT_NAME_LOWERCASE_FOR_SEARCH, vaultNameToIndex))
```

However, this might be over-engineering. If vaults truly cannot have empty names (enforced elsewhere), this check is unnecessary.

---

## Minor Suggestions

### 1. Consider Legacy Boost Config Impact
**Observation**: `SearchBoostConfig.legacy()` exists for backward compatibility. New field won't be in legacy config.

**Suggestion**: Verify whether legacy config needs `vaultNameForSearchBoost = 0.5f` or if it should use a different value (0.0f to disable, or 0.5f to match standard). This depends on whether legacy tests should include vault name searching.

### 2. Field Storage Clarification
**Observation**: Plan uses `typicalTextField()` without explicit `Field.Store` parameter, relying on default from config.

**Suggestion**: Make it explicit like note name does:
```kotlin
doc.add(typicalTextField(IndexDocumentFieldName.VAULT_NAME_LOWERCASE_FOR_SEARCH, note.vault.nameLowercase, Field.Store.NO))
```

This makes intent clear: we're indexing for search only, not retrieval.

### 3. Test Scenario Coverage
**Nice-to-have**: Add a test for multi-word vault names with special characters (e.g., "my-kotlin_notes") to verify FileNameAnalyzer tokenization works as expected.

---

## Simplification Opportunities (PARETO)

### No Over-Engineering Detected
**Assessment**: The plan delivers exactly what's needed without unnecessary complexity. The approach:
- ✅ Reuses existing patterns (FileNameAnalyzer, exhaustive when)
- ✅ Minimal code changes (5 files modified, ~10 lines total)
- ✅ No new abstractions or infrastructure
- ✅ Straightforward testing approach

This is a **good example** of 80/20 implementation - simple, focused, maintainable.

The one thing we're NOT doing is adding `VAULT_NAME_EXACT` field (mentioned in PRIVATE notes). This is **correct** - PARETO principle applies here. Vault names are typically simple identifiers, not compound terms like "JvmInline". The FileNameAnalyzer is sufficient.

---

## Strengths

### 1. Excellent Pattern Consistency
The plan perfectly mirrors the existing `NOTE_NAME_LOWERCASE_FOR_SEARCH` field:
- Same analyzer type (FILE_NAME_FOR_SEARCH)
- Same enum structure
- Same exhaustive when enforcement
- Follows all existing conventions

### 2. Comprehensive Research
PLANNER did thorough homework:
- Correct file paths and line numbers
- Understanding of analyzer behavior
- Multi-vault test patterns identified
- Build order dependencies documented

### 3. Clear Implementation Order
The step-by-step sequence ensures compilation safety:
1. Enum (foundation)
2. Config (parameter definition)
3. Extension (connection)
4. Factory (population)
5. Query (activation)
6. Tests (validation)

This minimizes compilation errors during development.

### 4. Good Edge Case Awareness
Plan considers:
- Empty vault names
- Special characters in vault names
- Case sensitivity
- Multi-vault scenarios
- Rollback strategy

### 5. Explicit Rollback Strategy
Having a tiered rollback approach shows production-readiness thinking:
1. Quick disable (remove from query fields)
2. Full removal (if needed)
3. No forced index rebuild required

---

## Verdict

- [ ] APPROVED - Ready for implementation
- [x] APPROVED WITH MINOR REVISIONS - Proceed after addressing critical issues
- [ ] NEEDS REVISION - Significant rework required
- [ ] REJECTED - Fundamental issues, needs complete rethink

**Required Before Implementation**:
1. **CRITICAL**: Resolve boost value discrepancy (use 0.5f as confirmed in design decision)
2. **CRITICAL**: Remove `#QUESTION_FOR_HUMAN` section from plan (decision already made)
3. **IMPORTANT**: Refine test structure to follow `ExactSearchIntegTest.kt` pattern (notes inside describe blocks)
4. **IMPORTANT**: Address vault name verification in tests (document actual names or control them)

**After Addressing Above**: The plan is solid and ready for implementation. The core technical approach is sound, follows all project conventions, and delivers value without unnecessary complexity.

---

---

## Iteration 1 Review

### Critical Issues Status
- **Boost Value Mismatch (0.8f → 0.5f)**: ✅ **RESOLVED** - All references updated to 0.5f, #QUESTION_FOR_HUMAN removed
- **Test Structure Refinements**: ✅ **RESOLVED** - Removed setupWorkspace(), notes now created inside describe blocks
- **Vault Name Verification in Tests**: ✅ **RESOLVED** - Tests will document actual vault names being used

### Rejected Feedback Assessment

#### 1. Empty Vault Name Defensive Check - ✅ **ACCEPT REJECTION**
**Reasoning**: Valid PARETO principle application
- If empty vault names are possible, it's a bug in vault creation logic (should be fixed at source)
- No evidence that empty names are allowed in the system
- Defensive code would paper over real issue rather than fixing it
- Following KISS - don't add code for impossible scenarios
**Verdict**: Correctly rejected

#### 2. Multi-word Vault Name Special Test - ✅ **ACCEPT REJECTION**
**Reasoning**: Valid ROI argument
- FileNameAnalyzer already proven with note names (same analyzer, same behavior)
- Integration tests will implicitly verify tokenization works correctly
- Dedicated test would be testing the analyzer, not our feature
- Delivers 80% value without this test
**Verdict**: Correctly rejected (good PARETO thinking)

### Additional Accepted Feedback
- **Legacy Config**: ✅ Properly addressed - explicitly adds `vaultNameForSearchBoost = 0.5f` to legacy() factory
- **Field.Store Explicit**: ✅ Properly addressed - now shows `Field.Store.NO` explicitly for clarity

### Convergence Decision
**✅ CONVERGED - Ready for implementation**

All critical issues have been resolved. The plan:
- ✅ Uses correct boost value (0.5f) consistently
- ✅ Follows project patterns (ExactSearchIntegTest structure)
- ✅ Documents vault name handling in tests
- ✅ Maintains simplicity (rejected over-engineering)
- ✅ Maintains legacy config compatibility
- ✅ Makes field storage intent explicit

The rejected feedback has sound reasoning based on PARETO and KISS principles. The PLANNER correctly balanced thoroughness with simplicity.

### Blocking Issues
**NONE** - All blocking issues have been resolved.

### Technical Soundness Check
- ✅ DRY: No problematic knowledge duplication
- ✅ SRP: Each component has single responsibility
- ✅ KISS: Simple solution, no over-engineering
- ✅ Explicit: Clear naming, obvious intent
- ✅ Compile-time safety: Exhaustive when enforces completeness
- ✅ Pattern consistency: Follows existing codebase patterns perfectly
- ✅ Test coverage: Adequate scenarios for initial implementation

**Plan is ready for implementation.** 🚀

---

## Original Review (Iteration 0)

## Review Summary
**NEEDS REVISION** - The plan has solid technical fundamentals and follows existing patterns well, but there is a **critical discrepancy** between the confirmed design decision and the implementation plan that must be resolved before proceeding.
