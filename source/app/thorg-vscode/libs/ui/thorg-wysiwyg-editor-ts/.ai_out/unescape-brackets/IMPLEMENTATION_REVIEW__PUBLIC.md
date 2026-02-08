# Implementation Review: Bracket Unescaping

## Overall Assessment: PASS

The implementation correctly solves the bracket escaping problem using the idiomatic Milkdown approach identified in the research phase. The code is clean, follows CLAUDE.md standards, and tests validate the expected behavior.

---

## Summary

**What Changed:**
- Added a custom `text` handler in `ThorgMarkdownEditor.tsx` that post-processes the output of `state.safe()` to unescape brackets (`\[`, `\]`, `\(`, `\)`)
- Added 3 integration tests in `src/test/usecase/bracket-escaping.test.tsx` covering wiki-links, empty link syntax, and mixed brackets

**Approach Alignment:**
The implementation follows **Approach A (Custom text handler)** exactly as recommended in the research document. This is the correct choice per PARETO - simple post-processing that delivers the required functionality.

---

## Critical Issues

**None.**

---

## Important Issues

**None.**

The implementation is sound.

---

## Suggestions (Non-Blocking)

### 1. Consider Extracting the Handler to a Named Function

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx`

Currently the handler is an inline anonymous function. For improved readability and potential reuse, it could be extracted:

```typescript
// Could be:
function unescapeBracketsInText(
  node: Text,
  _parent: Parents | undefined,
  state: State,
  info: Info
): string {
  const escaped = state.safe(node.value, { ...info, encode: [] });
  return escaped
    .replace(/\\\[/g, '[')
    .replace(/\\\]/g, ']')
    .replace(/\\\(/g, '(')
    .replace(/\\\)/g, ')');
}
```

**However**, this is a minor improvement. The current inline approach is acceptable since the function is only used in one place and the comment above it explains the WHY clearly.

**Verdict:** Nice-to-have, not required.

### 2. Tests Could Use Positive Assertions

The tests assert that escaped brackets are NOT present (`not.toContain('\\[')`), which is correct for the requirement. However, adding positive assertions for the expected content would make tests more robust:

```typescript
// Current (sufficient):
expect(lastEdit.outMarkdown).not.toContain('\\[');

// Could also add:
expect(lastEdit.outMarkdown).toContain('[[my-wiki-link]]');
```

**Verdict:** Nice-to-have. Current negative assertions adequately validate the requirement.

---

## Test Review

### Location
Tests are correctly placed in `src/test/usecase/bracket-escaping.test.tsx` as specified.

### BDD Pattern
Tests follow the GIVEN/WHEN/THEN pattern correctly:
- `describe('GIVEN editor with content containing brackets')`
- `it('WHEN user types wiki-link THEN markdown output preserves double brackets')`

### Coverage
Three test cases cover the main scenarios:
1. Wiki-link syntax `[[...]]` - core use case
2. Empty link syntax `[]()` - secondary use case
3. Mixed brackets `[brackets]` and `(parentheses)` - general case

### Test Quality
- Uses proper async patterns (`waitFor` with timeouts)
- Collects edits in array for inspection
- Validates actual output, not implementation details
- No blind delays

### Minor Observation
The test simulates user input via `fireEvent.input()` with textContent manipulation. This works but is somewhat indirect for ProseMirror. However, since tests pass and validate the correct behavior, this is acceptable.

---

## Code Quality Checklist

| Criterion | Status | Notes |
|-----------|--------|-------|
| KISS | PASS | Simple string replacement, no over-engineering |
| SRP | PASS | Handler does one thing: unescape brackets |
| DRY | PASS | No duplication |
| Explicit | PASS | Clear comment explains WHY the handler exists |
| No Hacks | PASS | Uses documented Milkdown API (`remarkStringifyOptionsCtx`) |
| Type Safety | PASS | No `any` types, TypeScript types used correctly |
| Comments | PASS | WHY comment present (lines 62-65) |

---

## Integration Check

| Check | Status |
|-------|--------|
| All existing tests pass | PASS (23 tests) |
| No breaking changes to API | PASS |
| Import added correctly | PASS (`remarkStringifyOptionsCtx` from `@milkdown/core`) |
| Integrates with existing `.config()` block | PASS |

---

## Caveats Acknowledged

The research document identified these known limitations:
1. May unescape intentionally escaped brackets (edge case)
2. Does NOT parse wiki-links as a proper node type
3. Works only for text nodes

These are acceptable trade-offs per PARETO principle (80/20 rule).

---

## Verdict: APPROVE

The implementation:
- Solves the stated problem correctly
- Uses the idiomatic Milkdown approach
- Follows CLAUDE.md standards
- Has adequate test coverage
- All tests pass

**Recommendation:** Merge as-is.
