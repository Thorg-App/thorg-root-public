# Private Context: doc-val-lenient-read

## Analysis Notes

### Current Implementation Flow
1. `read()` calls `parseAndValidate(rawJsonObject)`
2. `parseAndValidate()` calls:
   - `validateRootDoc(objMap)` - throws if `_top_level__thorg_doc_do_not_edit` missing
   - `extractVaults(objMap)` - uses `DocValUtil.extract()` which throws if doc field missing
3. Both paths fail when doc fields are absent

### Why This Design Exists
The original implementation likely assumed workspace_config.json would always be written by Thorg (which adds doc fields). However, this causes issues when:
- User manually edits the file
- File was created by older Thorg version
- File was migrated from another system

### Review Feedback Analysis

#### CRITICAL: Do NOT add `extractValueOnly()` to DocValUtil
**Decision: ACCEPTED**

The reviewer correctly identified that my original approach violated principles:
- **SRP:** `DocValUtil` is for DocVal pattern (value + doc pairs). A value-only method doesn't belong.
- **YAGNI:** No other consumer needs lenient extraction today.
- **Scope:** Keeps changes in `thorgCore` only, no `asgardCore` changes.

The inline extraction is ~10 lines and self-contained. If needed elsewhere in the future, we can refactor then.

#### MINOR: Delete `validateRootDoc()` entirely
**Decision: ACCEPTED**

"Optionally" was weak language. Dead code is technical debt - delete it.

#### MINOR: Clarify return type change
**Decision: ACCEPTED**

Good feedback - the plan should explicitly show:
- `extractVaults()` signature change: `DocVal<Vaults>` -> `Vaults`
- `parseAndValidate()` usage change: `vaultsDocVal.value` -> `extractVaults(objMap)`

#### Additional Suggestions

**Test cleanup with afterTest hook:**
**Decision: REJECTED**
- Out of scope for this change
- We're modifying test assertions, not test infrastructure
- Keep the change focused on the feature

**Rename `extractVaults()` to `extractVaultsData()`:**
**Decision: REJECTED**
- Method returns `Vaults` type - self-documenting
- Adding "Data" suffix is redundant noise
- Existing name is fine

**Add test for `_doc_format__thorg_doc_do_not_edit`:**
**Decision: ACCEPTED**
- Good catch for thoroughness
- All three doc fields should be tested for missing case

### Alternative Approaches Considered (and Rejected)

**Option: Make DocValUtil.extract() lenient**
- Rejected: Would change behavior for ALL callers of DocValUtil
- Some callers might legitimately want strict validation

**Option: Add boolean parameter to DocValUtil.extract()**
- Rejected: Complicates API, unclear naming
- Better to have clear separation of concerns

**Option: Keep extraction in DocValUtil (original plan)**
- Rejected after review: SRP violation, YAGNI applies
- Inline in WorkspaceConfigJson is simpler and more appropriate

### Method Naming Rationale
`extractVaults()` name stays the same because:
- Return type change to `Vaults` is self-documenting
- Adding "Data" or "Only" suffix is redundant
- Callers don't care about the internal implementation change

### Test Impact Analysis
Two tests currently verify strict behavior:
1. "should throw exception when top-level doc field is missing"
2. "should throw exception when vaults doc field is missing"

These tests document the OLD intended behavior. Changing them is correct because:
- The behavior WAS intentional but is now being changed intentionally
- The tests should reflect NEW requirements

Added test for `_doc_format__thorg_doc_do_not_edit` missing for completeness.

### Edge Cases Reviewed
- Empty object `{}`: Still fails (missing `vaults`)
- Missing `vaults` with doc present: Still fails (data is required)
- `vaults: null`: Still fails (wrong type)
- Extra unknown fields: Still preserved (existing behavior)

### Risk Assessment
- **Breaking change:** No - this is MORE permissive, not less
- **Data loss risk:** None - doc fields are auto-generated, not user data
- **Regression risk:** Low - read path gets simpler, write path unchanged

### Performance Impact
- Negligible - removes validation, slightly faster read

## Final Change Scope

| Module | Files Changed |
|--------|---------------|
| thorgCore | `WorkspaceConfigJson.kt`, `WorkspaceConfigJsonTest.kt` |
| asgardCore | None (reduced scope from original plan) |

This is a cleaner, more focused change than the original plan.
