# Plan Review: Frontmatter Validation for Native Editor Changes

## Executive Summary

The plan is well-structured and follows existing patterns in the codebase. The approach of adding two distinct enum values (`FRONTMATTER_NOT_PRESENT`, `FRONTMATTER_MISSING_ID`) is the right choice for compile-time safety and clean client handling. However, there are a few issues that need attention before implementation.

**Overall Assessment: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

None identified.

---

## Major Concerns

### MC-1: ID Validation Logic Location - Potential Code Smell

**Concern:** The plan places ID validation inside `handleChangeFromNative()` method, which already handles parsing. Adding JSON parsing and field inspection there may violate SRP.

**Why:** The method currently handles:
1. Document parsing (frontmatter vs markdown-only)
2. YAML-to-JSON conversion
3. Calling `handleChangeInternal()`

Adding a 4th responsibility (frontmatter field validation) increases cognitive load.

**Suggestion:** Consider extracting validation to a small helper function:
```kotlin
private fun validateFrontmatterHasId(frontmatterJson: String): MarkdownEditorChangeResult? {
    val jsonElement = Json.parseToJsonElement(frontmatterJson)
    return if (jsonElement is JsonObject && jsonElement.containsKey("id")) null
           else MarkdownEditorChangeResult.FrontmatterMissingId
}
```

This is a **minor architectural suggestion**, not a blocker.

---

### MC-2: Missing Test for Empty `id` Value Edge Case

**Concern:** The plan acknowledges the edge case "id field with empty value: `---\nid: \n---`" but defers it as "could be PROCESSED or add future validation."

**Why:** Leaving this undefined creates ambiguity. The design doc says "Without a note ID, we cannot support features such as visit-history." An empty string is effectively the same as no ID.

**Suggestion:** Either:
1. **Validate non-empty** (recommended): Add `frontmatterJson.containsKey("id") && idValue.isNotBlank()` check
2. **Document the explicit choice**: If empty `id` is intentionally allowed, document WHY in the code

For 80/20, option 1 adds minimal complexity and catches the real failure case.

---

## Simplification Opportunities (PARETO)

### SO-1: Consolidate Error Constants

**Current approach:** Plan mentions adding `Constants.FrontMatter.ID = "id"` as a "consider" item.

**Simpler alternative:** Just use the literal `"id"` inline. It's used exactly once, and the constant adds indirection without value.

**Value:** Less code, no navigation needed to understand what `ID` means.

---

### SO-2: Consider Merging Two New Statuses into One

**Current approach:** Two separate statuses: `FRONTMATTER_NOT_PRESENT` and `FRONTMATTER_MISSING_ID`.

**Alternative:** Single status `INVALID_FRONTMATTER` with a reason field distinguishing the cases.

**Analysis:** However, the plan's rationale for two statuses is correct:
- Compile-time exhaustive handling in `when` expressions
- No string parsing needed on client
- Follows existing patterns (`MALFORMED` vs `VALIDATION_ERROR`)

**Verdict:** Keep the two-status approach. The slight increase in enum values is worth the type safety.

---

## Minor Suggestions

### MS-1: Test Naming Consistency

The plan proposes test names like `"GIVEN document with frontmatter missing 'id' field from native editor"`. Ensure this follows the exact pattern used in existing tests (see line 520: `"GIVEN document without frontmatter from native editor"`).

### MS-2: Documentation Phase Placement

Phase 6 (Update Documentation) is correctly placed last, but ensure it includes updating the `Key Data Types` table in the design doc with the new `MarkdownEditorChangeResult` variants.

### MS-3: Error Message Clarity

The proposed messages are good:
- `"Document is missing frontmatter"`
- `"Frontmatter is missing required 'id' field"`

Consider making them more actionable:
- `"Document is missing frontmatter - add frontmatter with 'id' field to enable WYSIWYG editing"`
- `"Frontmatter is missing required 'id' field - add 'id: <unique-id>' to frontmatter"`

This helps the client display a more helpful call-to-action. However, this may be overkill if the client adds its own contextual help.

---

## Strengths

1. **Correct design choice**: Two distinct statuses vs. single status with reason field is the right call for compile-time safety.

2. **Clear phased approach**: Dependencies between phases are correctly identified and ordered.

3. **Thorough edge case analysis**: The testing strategy table covers key scenarios (no frontmatter, malformed, missing id, valid).

4. **Security awareness**: The plan correctly notes that `handleChangeFromWebview()` is not affected since it receives pre-validated content.

5. **KISS-compliant validation**: Only checking for key presence (not format/non-empty) is an appropriate 80/20 trade-off (though see MC-2 regarding empty values).

6. **Good acceptance criteria**: AC1-AC7 are specific and testable.

7. **Risk mitigation**: Explicitly acknowledging that the existing test at line 520-577 will fail and needs updating shows good awareness of breaking changes.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **Address MC-2**: Decide on empty `id` value handling. Recommend validating non-empty to prevent silent failures downstream. This is a small addition:
   ```kotlin
   val idValue = frontmatterMap["id"]
   if (idValue == null || (idValue is JsonPrimitive && idValue.content.isBlank())) {
       return MarkdownEditorChangeResult.FrontmatterMissingId
   }
   ```

2. **Add test case for empty `id`**: Include in Phase 5 testing:
   - Input: `---\nid: \n---\n# content`
   - Expected: `FRONTMATTER_MISSING_ID`

### Optional Improvements (Nice-to-have)

- Extract ID validation to a helper function (MC-1)
- Skip adding `Constants.FrontMatter.ID` constant (SO-1)
- Consider more actionable error messages (MS-3)

---

## Files Referenced

- Plan: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/.ai_out/split-markdown-api-request/add-different-call-pattern-from-native-markdown/PLANNER__PUBLIC.md`
- Design doc: `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`
- Frontmatter design: `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.vsc.design.frontmatter-with-id-is-essential.md`
- API Response: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/MarkdownEditorChangeApiResponse.kt`
- Internal Result: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/vsc/MarkdownEditorChangeResult.kt`
- Implementation: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`
- Tests: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt`
