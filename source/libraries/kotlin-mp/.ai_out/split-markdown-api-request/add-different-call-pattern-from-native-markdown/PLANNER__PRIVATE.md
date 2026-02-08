# PLANNER Internal State

## Session Info
- Created: 2026-02-03
- Last Updated: 2026-02-03 (Iteration 2)
- Task: Add frontmatter validation for native editor changes
- Branch: add-different-call-pattern-from-native-markdown
- Status: **CONVERGED** - Ready for implementation

## Iteration History

### Iteration 1
- Created initial plan with two new status values approach
- Identified 6 phases for implementation
- Deferred empty `id` validation per 80/20 principle

### Iteration 2 (Current)
- Reviewed feedback from PLAN_REVIEWER
- **ACCEPTED** MC-2: Empty `id` edge case handling
  - Rationale: Empty/blank `id` is semantically equivalent to missing `id`
  - The design doc's "Without note ID" requirement applies equally
  - Minimal complexity increase for significant robustness
- **ACCEPTED** test case for empty `id`
- **NOTED** optional improvements (MC-1, SO-1, MS-3) - not blocking

## Files Analyzed

### Core Implementation Files
- `ThorgMarkdownEditorModelImpl.kt` - Main logic, line 68-86 handles MarkdownOnly case
- `MarkdownEditorChangeResult.kt` - Sealed class with 4 variants
- `MarkdownEditorChangeApiResponse.kt` - API enum with 4 values
- `MarkdownEditorChangeApiResponseMapper.kt` - Maps internal to API
- `MarkdownUtil.kt` - `trySplit()` returns `ParsedNativeDocument` sealed class

### Test Files
- `ThorgMarkdownEditorModelImplTest.kt` - Line 520-577 tests "document without frontmatter" - expects PROCESSED

### Design Docs
- `t.int.vsc.design.frontmatter-with-id-is-essential.md` - Requirements source
- `t.int.vsc.design.WYSIWYG-editor-server-modeling.md` - API documentation

## Design Decision Made
Chose **Multiple Status Approach** over single-status-with-reason because:
1. Compile-time safety via exhaustive `when`
2. Clearer API semantics for client
3. Follows existing codebase patterns
4. Simpler client-side handling (no string parsing)

## Key Code Locations

### Where to add validation (ThorgMarkdownEditorModelImpl.kt)
```kotlin
// Line 68-73: Current handling of MarkdownOnly
is ParsedNativeDocument.MarkdownOnly -> {
    // No frontmatter found - entire content is Markdown
    markdown = parsedDocument.markdownRaw
    frontmatterJson = null  // <-- THIS NEEDS TO RETURN FrontmatterNotPresent instead
}
```

### Where to check for 'id' field
After line 79 (yamlToJsonResult is Success), before assigning frontmatterJson:
```kotlin
// Need to parse JSON and check for "id" key with non-blank value
val frontmatterMap = Json.parseToJsonElement(yamlToJsonResult.json)
if (frontmatterMap !is JsonObject) {
    return MarkdownEditorChangeResult.FrontmatterMissingId
}
val idValue = frontmatterMap["id"]
if (idValue == null || (idValue is JsonPrimitive && idValue.content.isBlank())) {
    return MarkdownEditorChangeResult.FrontmatterMissingId
}
```

### Constants location
`Constants.kt` line 147-149 has `FrontMatter.UPDATED` - adding constant is OPTIONAL per SO-1

## Test That Will Need Update
Line 520-577: "GIVEN document without frontmatter from native editor"
- Currently expects: `MarkdownEditorChangeResult.Processed`
- Should expect: `MarkdownEditorChangeResult.FrontmatterNotPresent`

## Review Feedback Resolution

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| MC-1: Extract validation to helper | OPTIONAL | Good SRP, but not blocking |
| MC-2: Handle empty `id` | ACCEPTED | Semantically equivalent to missing |
| SO-1: Skip ID constant | ACCEPTED | Single use, inline literal OK |
| SO-2: Keep two statuses | CONFIRMED | Type safety worth it |
| MS-1: Test naming | NOTED | Follow existing patterns |
| MS-2: Doc phase placement | CONFIRMED | Phase 6 is correct |
| MS-3: Actionable messages | DEFERRED | Client-side concern |

## No Questions for Human
The design doc is clear about requirements. Implementation approach follows existing patterns.
Review feedback has been addressed. Plan is converged.
