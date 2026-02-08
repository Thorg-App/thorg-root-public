# Plan Review: DocVal Explicit Naming Refactoring

## Executive Summary

The implementation plan is well-structured and follows DRY principles by centralizing suffix logic in `DocValUtil`. However, there is one **critical gap**: the plan claims a requirement to "Move WorkspaceConfigJson-agnostic logic to DocValUtil" but fails to address it. The plan only handles the naming convention change. Otherwise, the approach is sound and appropriately scoped.

## Critical Issues (BLOCKERS)

### 1. Missing Requirement: "Move WorkspaceConfigJson-agnostic logic to DocValUtil"

- **Issue**: The original requirements state: "Move WorkspaceConfigJson-agnostic logic to DocValUtil". The plan does not address this at all.
- **Impact**: If this is a real requirement, the plan is incomplete. The `TOP_LEVEL_DOC_FIELD` and `DOC_FORMAT_FIELD` constants could arguably be part of this, but there is no mention of extracting any validation or conversion logic from `WorkspaceConfigJson` to `DocValUtil`.
- **Recommendation**: Clarify whether this requirement is still valid. If yes, identify what specific logic should move (e.g., `validateRootDoc` generic portions?). If no, remove from requirements.

### 2. Inconsistent Naming in Requirements vs Plan

- **Issue**: Requirements state `_docFormat` should become `_docFormat__thorg_doc_do_not_edit`, but the plan defines constant as `DOC_FORMAT_FIELD = "_docFormat$DOC_SUFFIX"` which would result in `_docFormat__thorg_doc_do_not_edit`.
- **Impact**: This is actually correct, but the plan should explicitly show the resulting value to avoid confusion.
- **Recommendation**: Add a table showing old -> new field name mappings at the top of the plan for clarity.

## Major Concerns

### 1. Step 3 Test Updates Are Incomplete

- **Concern**: Step 3 says to update test data from `settings_doc` to `settings__thorg_doc_do_not_edit`, but the existing `DocValUtilTest` tests use `settings_doc` which is hardcoded in the test expectations. The plan does not fully specify that the `extract()` and `toMap()` method signatures remain unchanged but their internal logic changes.
- **Why**: The tests validate error messages containing `[settings_doc]`. After the change, these would become `[settings__thorg_doc_do_not_edit]`.
- **Suggestion**: Explicitly state that:
  1. All test data field names change
  2. All assertion strings that contain the doc suffix pattern change
  3. The round-trip test will still pass without modification (since it's symmetric)

### 2. Missing Verification Step for Hardcoded References

- **Concern**: The risk table mentions "grep for `_doc` patterns after completion" but this is not a formal step.
- **Why**: There could be hardcoded `_doc` references elsewhere in the codebase.
- **Suggestion**: Add a formal verification step:
  ```bash
  rg --type kotlin "_doc" --glob "!*Test*" | grep -v "DOC_"
  ```

## Simplification Opportunities (PARETO)

### 1. `isDocField()` Utility May Be YAGNI

- **Current approach**: Add `isDocField(fieldName: String): Boolean` method
- **Simpler alternative**: Don't add it until there's a concrete use case
- **Value**: One less method to maintain, test, and document. If needed later, easy to add.
- **Verdict**: Non-blocking, but worth considering. If there's no current caller, defer adding it.

### 2. Consider Simpler Constant Names

- **Current approach**: `TOP_LEVEL_DOC_FIELD`, `DOC_FORMAT_FIELD`
- **Alternative**: These names are fine, but ensure they match the semantic meaning. `TOP_LEVEL_DOC_FIELD` corresponds to what was `_doc` (root-level description), which is slightly confusing since `_doc` didn't have "top_level" in its name.
- **Value**: Clarity for future maintainers.

## Minor Suggestions

1. **Add explicit old/new mapping table at start of plan** for quick reference:
   | Context | Old | New |
   |---------|-----|-----|
   | Field doc suffix | `_doc` | `__thorg_doc_do_not_edit` |
   | Format field | `_docFormat` | `_docFormat__thorg_doc_do_not_edit` |
   | Root doc field | `_doc` | `_top_level__thorg_doc_do_not_edit` |

2. **Step 5 line references**: Line numbers may be inaccurate. Better to reference by method name only (e.g., "in `write()` method").

3. **Step 6 clarification on `unknownField_doc`**: The plan says "(keep as-is, it's testing unknown field preservation)" but this is ambiguous. The test preserves user's unknown fields with their original naming. This should remain `unknownField_doc` because it's user data, not Thorg-generated data. This is correct but could be clearer.

4. **Consider adding a negative test**: After refactoring, add a test that verifies old `_doc` suffix is NOT recognized (to confirm backward compatibility is intentionally broken).

## Strengths

1. **DRY compliance**: Centralizing the suffix in `DOC_SUFFIX` constant is the right approach.
2. **Clear step dependencies**: The dependency graph is correct and well-documented.
3. **Comprehensive file identification**: All 6 affected files are correctly identified.
4. **Test strategy included**: Both update and verification commands are provided.
5. **Risk assessment included**: Risks are identified with mitigations.
6. **No backward compatibility simplifies implementation**: Clean break is simpler than migration path.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale**: The plan is fundamentally sound for the naming refactoring. However:
1. **Clarify or remove** the "Move WorkspaceConfigJson-agnostic logic to DocValUtil" requirement. If it was addressed by adding constants, state this explicitly. If there's more to move, add steps.
2. **Consider deferring `isDocField()`** if there are no current callers.
3. Minor documentation improvements would help.

The plan can proceed after clarifying item #1. If the requirement was just about the constants (which the plan does add), then the plan is complete and can be approved as-is.
