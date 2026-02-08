# Implementation Plan: Frontmatter Validation for Native Editor Changes

**STATUS: CONVERGED**

---

## Revision History

### Iteration 2 (Current)
**Incorporated Review Feedback:**

1. **MC-2 ACCEPTED: Handle empty `id` edge case**
   - Rationale: An empty/blank `id` value is semantically equivalent to having no `id`. The design doc requirement "Without a note ID, we cannot support features such as visit-history" applies equally to blank values.
   - Change: Updated Phase 4 validation logic to check for non-blank `id` values.
   - Change: Updated Testing Strategy table (Section 6) to include empty `id` test case.

2. **Test case for empty `id` ACCEPTED**
   - Added to Phase 5 as explicit test scenario.

**Optional Improvements Noted (not mandatory):**
- MC-1: Extract ID validation to helper function - recommended for cleaner SRP but not blocking.
- SO-1: Skip `Constants.FrontMatter.ID` constant - inline `"id"` literal is acceptable for single use.
- MS-3: More actionable error messages - deferred to client-side handling.

---

## 1. Problem Understanding

### Goal
When the native editor sends a document to `handleChangeFromNative()`, we need to validate that the document has proper frontmatter with a non-blank `id` field before processing. Documents without frontmatter or with frontmatter missing/blank the `id` field should result in an appropriate status response that allows the WYSIWYG editor to display a call-to-action for the user to fix the issue.

### Current State
1. Document with valid frontmatter and `id` field -> PROCESSED
2. Document with malformed YAML -> MALFORMED
3. Document without frontmatter -> PROCESSED (with `frontmatterJson = null`) **<-- Needs to change**
4. Document with frontmatter but missing `id` -> PROCESSED **<-- Needs to change**
5. Document with frontmatter but blank `id` -> PROCESSED **<-- Needs to change**

### Requirements (from design doc `t.int.vsc.design.frontmatter-with-id-is-essential.md`)
- Frontmatter is essential - block functionality until fixed
- Without frontmatter, we don't have a note ID
- Without note ID, features like visit-history cannot work
- User should be routed to fix the file via call-to-action

### Constraints
- API response must clearly indicate the specific problem
- Client (WYSIWYG editor) needs to display appropriate call-to-action
- Solution should be simple and maintainable (80/20 principle)
- Compile-time safety preferred (exhaustive `when` handling)

---

## 2. Design Decision: Multiple Status Approach

### Recommendation: Add Distinct Enum Values

I recommend **Option 2: Multiple status approach** with new enum values:
- `FRONTMATTER_NOT_PRESENT`
- `FRONTMATTER_MISSING_ID`

### Rationale

1. **Clearer API Semantics**: Each status has a single, unambiguous meaning. The client does not need to parse the `message` string to determine the specific problem.

2. **Compile-Time Safety**: Adding new sealed class variants forces exhaustive handling in all `when` expressions. If we only use the `reason` string, the compiler cannot help catch missing cases.

3. **Simpler Client Logic**: Client can use a simple `switch` on status rather than string parsing:
   ```typescript
   switch (response.status) {
     case 'frontmatter_not_present':
       showFixFrontmatterAction();
       break;
     case 'frontmatter_missing_id':
       showAddIdAction();
       break;
     case 'malformed':
       showFixYamlAction();
       break;
   }
   ```

4. **Follows Existing Pattern**: The codebase already uses distinct status values for different error conditions (`VALIDATION_ERROR` vs `MALFORMED`).

5. **KISS Compliant**: Three distinct statuses is simpler than one status with a reason field that must be parsed.

### Alternative Considered: Single Status with Reason
- Pros: Fewer enum values
- Cons: Client must parse strings, no compile-time safety for client-side handling, harder to maintain

---

## 3. High-Level Architecture

### Components Affected

```
MarkdownEditorChangeStatus (enum)     <- Add 2 new values
MarkdownEditorChangeResult (sealed)   <- Add 2 new subclasses
ThorgMarkdownEditorModelImpl          <- Add validation logic
MarkdownEditorChangeApiResponseMapper <- Add new mappings
ThorgMarkdownEditorModelImplTest      <- Add test coverage
```

### Data Flow

```
Native Editor Request
       |
       v
MarkdownUtil.trySplit()
       |
       +---> ParsedNativeDocument.MarkdownOnly
       |         |
       |         v
       |     Return FRONTMATTER_NOT_PRESENT (NEW)
       |
       +---> ParsedNativeDocument.WithFrontmatter
                 |
                 v
            tryConvertYamlToJson()
                 |
                 +---> Malformed YAML -> Return MALFORMED (existing)
                 |
                 +---> Valid JSON -> validateFrontmatterHasId()
                                           |
                                           +---> No 'id' or blank 'id' -> Return FRONTMATTER_MISSING_ID (NEW)
                                           |
                                           +---> Has non-blank 'id' -> Continue to handleChangeInternal()
```

---

## 4. Implementation Phases

### Phase 1: Add API Status Values
**Goal**: Extend the API contract with new status values.

**Files to Modify**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/MarkdownEditorChangeApiResponse.kt`

**Key Steps**:
1. Add `FRONTMATTER_NOT_PRESENT` enum value with `@SerialName("frontmatter_not_present")`
2. Add `FRONTMATTER_MISSING_ID` enum value with `@SerialName("frontmatter_missing_id")`

**Dependencies**: None

**Verification**: Compiles successfully

---

### Phase 2: Add Internal Result Types
**Goal**: Extend internal result sealed class for new error states.

**Files to Modify**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/vsc/MarkdownEditorChangeResult.kt`

**Key Steps**:
1. Add `FrontmatterNotPresent` data object with KDoc explaining the scenario
2. Add `FrontmatterMissingId` data object with KDoc explaining the scenario

**Dependencies**: Phase 1

**Verification**: Compiles successfully. Expect compile errors in mapper until Phase 3.

---

### Phase 3: Update Response Mapper
**Goal**: Map new internal results to API responses.

**Files to Modify**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponseMapper.kt`

**Key Steps**:
1. Add mapping for `FrontmatterNotPresent` -> `FRONTMATTER_NOT_PRESENT` with message "Document is missing frontmatter"
2. Add mapping for `FrontmatterMissingId` -> `FRONTMATTER_MISSING_ID` with message "Frontmatter is missing required 'id' field"

**Dependencies**: Phase 1, Phase 2

**Verification**: Compiles successfully. `when` expression is exhaustive.

---

### Phase 4: Implement Validation Logic
**Goal**: Add validation in `handleChangeFromNative()` for frontmatter presence and non-blank id field.

**Files to Modify**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

**Key Steps**:

1. **In `handleChangeFromNative()`**: Change the `MarkdownOnly` case to return `FrontmatterNotPresent` instead of continuing with `frontmatterJson = null`:
   ```kotlin
   is ParsedNativeDocument.MarkdownOnly -> {
       return MarkdownEditorChangeResult.FrontmatterNotPresent
   }
   ```

2. **After successful YAML-to-JSON conversion**: Add validation for non-blank `id` field:
   ```kotlin
   // After yamlToJsonResult is Success
   val frontmatterMap = Json.parseToJsonElement(yamlToJsonResult.json)
   if (frontmatterMap !is JsonObject) {
       return MarkdownEditorChangeResult.FrontmatterMissingId
   }
   val idValue = frontmatterMap["id"]
   if (idValue == null || (idValue is JsonPrimitive && idValue.content.isBlank())) {
       return MarkdownEditorChangeResult.FrontmatterMissingId
   }
   ```

3. **Optional: Add constant for "id" field**: Using inline literal `"id"` is acceptable for single use. Only add constant if there are multiple usages.

**Dependencies**: Phase 2

**Verification**:
- Compiles successfully
- Existing tests for valid frontmatter still pass
- Existing test for malformed YAML still passes

---

### Phase 5: Add Test Coverage
**Goal**: Verify new validation behavior with unit tests.

**Files to Modify**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt`

**Key Steps**:

1. **Modify existing test for document without frontmatter**:
   - Current test at line 520-577 expects `PROCESSED` with null `frontmatterJson`
   - Change expectation to `FrontmatterNotPresent` result
   - Verify no event is emitted

2. **Add test: Document with frontmatter but missing 'id' field**:
   ```kotlin
   describe("GIVEN document with frontmatter missing 'id' field from native editor") {
       it("WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId result") {
           // Document: ---\ntitle: Test\n---\n# Content
           // Expected: FrontmatterMissingId
           // Verify: No event emitted
       }
   }
   ```

3. **[ADDED] Add test: Document with frontmatter containing empty/blank 'id' field**:
   ```kotlin
   describe("GIVEN document with frontmatter containing blank 'id' field from native editor") {
       it("WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId result") {
           // Document: ---\nid: \n---\n# content
           // Expected: FrontmatterMissingId
           // Verify: No event emitted
       }
   }
   ```

4. **Add test: Document with frontmatter containing 'id' field processes successfully**:
   - Ensure existing test at line 397-458 covers this (it does)
   - Optionally add explicit test to document the requirement

**Dependencies**: Phase 4

**Verification**: All tests pass, including new tests

---

### Phase 6: Update Documentation
**Goal**: Keep design docs in sync with implementation.

**Files to Modify**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`

**Key Steps**:
1. Update "Response Status Values" table to include new statuses
2. Update "Key Data Types" table with new `MarkdownEditorChangeResult` variants
3. Add clarifying note about frontmatter validation for native editor changes

**Dependencies**: Phase 5

**Verification**: Documentation accurately reflects implementation

---

## 5. Technical Considerations

### ID Field Validation
The validation should check that:
1. Frontmatter is present (not `ParsedNativeDocument.MarkdownOnly`)
2. Frontmatter YAML is valid (not malformed)
3. Frontmatter contains an `id` key with a non-blank value

We do NOT need to validate:
- That the `id` value matches a specific format (UUID, etc.)
- That the `id` value is unique

This follows the 80/20 principle - checking for presence with non-blank value catches the main failure cases without over-engineering.

### Error Message Content
Messages should be user-friendly and actionable:
- `FRONTMATTER_NOT_PRESENT`: "Document is missing frontmatter"
- `FRONTMATTER_MISSING_ID`: "Frontmatter is missing required 'id' field"
- `MALFORMED`: Keep existing message with YAML error details

### No Impact on Webview Flow
The `handleChangeFromWebview()` method is NOT affected because:
1. It receives pre-parsed `frontmatterJson`
2. If WYSIWYG is displaying content, frontmatter validation already passed
3. The WYSIWYG editor should not be active if frontmatter is invalid

---

## 6. Testing Strategy

### Scenarios to Test

| Scenario | Input | Expected Status | Event Emitted |
|----------|-------|-----------------|---------------|
| No frontmatter | `# Just markdown` | `FRONTMATTER_NOT_PRESENT` | No |
| Malformed YAML | `---\n[unclosed\n---\n# content` | `MALFORMED` | No |
| Missing 'id' key | `---\ntitle: Test\n---\n# content` | `FRONTMATTER_MISSING_ID` | No |
| Empty 'id' value | `---\nid: \n---\n# content` | `FRONTMATTER_MISSING_ID` | No |
| Valid frontmatter | `---\nid: abc123\n---\n# content` | `PROCESSED` | Yes |

### Edge Cases
1. Empty frontmatter: `---\n---\n# content` -> `FRONTMATTER_MISSING_ID`
2. Frontmatter with only whitespace: `---\n   \n---\n# content` -> `FRONTMATTER_MISSING_ID`
3. **[CLARIFIED]** Empty/blank 'id' value: `---\nid: \n---\n# content` -> `FRONTMATTER_MISSING_ID`
4. Whitespace-only 'id' value: `---\nid:    \n---\n# content` -> `FRONTMATTER_MISSING_ID`

### Integration Points
- Verify SSE event is NOT emitted for any frontmatter error case
- Verify file is NOT written for any frontmatter error case

---

## 7. Acceptance Criteria

1. **AC1**: When native editor sends document without frontmatter, API returns status `frontmatter_not_present`
2. **AC2**: When native editor sends document with frontmatter but no `id` field, API returns status `frontmatter_missing_id`
3. **AC2b**: When native editor sends document with frontmatter but blank/empty `id` value, API returns status `frontmatter_missing_id`
4. **AC3**: When native editor sends document with malformed YAML, API returns status `malformed` (unchanged)
5. **AC4**: When native editor sends document with valid frontmatter including non-blank `id`, API returns status `processed` (unchanged)
6. **AC5**: No SSE events are emitted for any frontmatter validation failure
7. **AC6**: All `when` expressions handling `MarkdownEditorChangeResult` are exhaustive (compile-time enforced)
8. **AC7**: Design documentation is updated to reflect new status values

---

## 8. Risks and Mitigations

### Risk: Breaking Existing Behavior
**Mitigation**: The test at line 520-577 will fail intentionally, confirming we're changing the expected behavior. Update the test expectation as part of Phase 5.

### Risk: Client Not Handling New Status
**Mitigation**: New status values degrade gracefully - client can treat unknown statuses as errors. Also, this is internal API so client updates are coordinated.

### Risk: Over-Engineering
**Mitigation**: We're adding exactly 2 new status values, each with a clear purpose. No complex parsing or reason codes. Follows existing patterns.

---

## 9. Open Questions

None at this time. The design decision is clear based on:
- Design doc requirements (frontmatter is essential)
- Existing code patterns (distinct status values for distinct states)
- KISS principle (explicit is better than implicit)
- Review feedback incorporated for blank `id` handling
