# Plan Review: Phase 0 - Dev Bootstrap Setup

## Executive Summary

The Phase 0 plan is **well-structured and comprehensive**. It correctly interprets the task requirements, follows the high-level design, and maintains appropriate scope boundaries. The implementation phases are logically ordered, interfaces match the high-level plan, and the testing strategy is adequate. Minor improvements around test DRYness and a small interface documentation clarification would strengthen it.

**Verdict: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

**None identified.**

---

## Major Concerns

### 1. Test Structure Could Be DRYer (Data-Driven)

**Concern**: The test structure in Phase 0.3 shows separate `it` blocks for each note target (e.g., `'welcome'`, `'features'`), which introduces some duplication.

**Why**: CLAUDE.md emphasizes: "In tests DRY by using data-driven tests to eliminate code duplication" (`in_tests__be_DRY_by_using_data_driven_tests.md`).

**Suggestion**: Use parameterized tests for the "existing note" scenarios:

```typescript
describe('GIVEN an existing note target', () => {
  const testCases = [
    { target: 'welcome', expectedTitle: 'Welcome Note', expectedId: 'note-001' },
    { target: 'features', expectedTitle: 'Features Overview', expectedId: 'note-003' },
  ];

  testCases.forEach(({ target, expectedTitle, expectedId }) => {
    it(`WHEN called with "${target}" THEN returns correct metadata`, async () => {
      const result = await resolver.getMetadataForWikiLink({ target });
      expect(result).toEqual({ title: expectedTitle, id: expectedId });
    });
  });
});
```

This retains GIVEN/WHEN/THEN clarity while eliminating duplicate test structure.

---

## Minor Suggestions

### 1. Interface Property Documentation

**Current**: The `WikiLinkTarget` interface documents `target` as "The note identifier/path from the wiki link".

**Suggestion**: Clarify that `target` is the **wiki link reference key** (e.g., `'welcome'`), not the note's unique `id`. The distinction is:
- `target`: The text inside `[[brackets]]` used to look up notes
- `id` (in `WikiLinkMetadata`): The unique note identifier for loop detection

This is implied but making it explicit prevents confusion. Example:

```typescript
export interface WikiLinkTarget {
  /**
   * The wiki link reference text (e.g., 'welcome' from [[welcome]]).
   * Used as lookup key to resolve the note.
   */
  readonly target: string;
  // ...
}
```

### 2. Consider `findNoteByTarget` Helper

**Current**: The plan exports `findNoteById` but the navigation handler uses `DEV_NOTES[wikiLinkTarget.target]` directly.

**Suggestion**: For consistency, consider adding a `findNoteByTarget(target: string)` helper function (or just keep the direct lookup since it's trivial). Not blocking - current approach is fine.

### 3. Test for Alias Field Passthrough

**Suggestion**: Add a test verifying that `getMetadataForWikiLink` works correctly when `WikiLinkTarget` includes an `alias` field. Since the current implementation ignores `alias` (which is correct), a test confirming this behavior documents the contract:

```typescript
it('WHEN called with target containing alias THEN alias does not affect lookup', async () => {
  const result = await resolver.getMetadataForWikiLink({ target: 'welcome', alias: 'Custom Alias' });
  expect(result?.title).toBe('Welcome Note'); // Alias doesn't change resolution
});
```

### 4. Note Indicator Placement in JSX

**Current**: Plan shows note indicator as a standalone `<div>` but doesn't specify exactly where in the JSX tree.

**Suggestion**: Place it inside the header section for better visual hierarchy:

```typescript
<header className="dev-bootstrap-app__header">
  <h1>Dev Bootstrap App - Bidirectional Sync Test</h1>
  <div className="dev-bootstrap-app__note-indicator">
    Current Note: {findNoteById(currentNoteId)?.title ?? 'Dev Document'}
  </div>
</header>
```

---

## Simplification Opportunities (PARETO)

| Current Approach | Simpler Alternative | Value |
|------------------|---------------------|-------|
| 8 separate test cases listed | Data-driven test with array of cases | Same coverage, less code, easier to extend |
| `findNoteById` function + direct `DEV_NOTES[target]` access | Keep both (they serve different purposes) | Current approach is already appropriate |

**Overall**: The plan already follows PARETO well. Phase 0 is appropriately scoped as infrastructure.

---

## Strengths

1. **Clear phase decomposition**: Breaking Phase 0 into 0.1-0.4 sub-phases with explicit dependencies is excellent for incremental implementation.

2. **Correct constraint handling**: The plan correctly notes that ThorgMarkdownEditor props are NOT modified in Phase 0 - the TODO comment pattern is the right approach.

3. **Interface alignment**: All interfaces (`WikiLinkTarget`, `WikiLinkMetadata`, `NoteContent`, `WikiLinkResolver`) exactly match the high-level plan definitions with appropriate `readonly` modifiers.

4. **Complete mock data coverage**: All 8 test scenarios from the supporting doc are represented in `DEV_NOTES` (basic links, aliased, transclusion, loop detection, self-reference, deep nesting).

5. **Appropriate error handling**: Using `null` returns instead of throwing for non-existent notes aligns with the resolver interface contract.

6. **Dev infrastructure patterns**: Using `console.log` and `alert()` in DevBootstrapApp is explicitly permitted per the supporting doc note - the plan correctly acknowledges this.

7. **Good file organization**: Types in `src/types/`, dev infrastructure in `src/dev/`, tests collocated with source.

8. **Stable references**: Using `useMemo` for `devWikiResolver` prevents unnecessary re-renders.

---

## Questions / Clarifications

1. **Barrel export scope**: The plan creates `src/types/index.ts` as a barrel export. Confirm this should only export from `wiki-link.ts` for now (not become a catch-all for all types).

2. **CSS specificity**: The note indicator CSS uses `prefers-color-scheme` media query. Confirm this aligns with the existing DevBootstrapApp CSS approach (it does - just verifying intentional consistency).

---

## Acceptance Criteria Verification

| Criterion | Addressed | Location in Plan |
|-----------|-----------|------------------|
| `DevWikiResolver.ts` exists in `src/dev/` | YES | Phase 0.2 |
| Implements `WikiLinkResolver` interface | YES | Phase 0.2 code sample |
| `DEV_NOTES` contains all test scenarios | YES | Phase 0.2 (8 notes listed) |
| `DevBootstrapApp` ready to wire resolver | YES | Phase 0.4 (TODO comment pattern) |
| Navigation handler implemented | YES | Phase 0.4 (`handleWikiLinkClick`) |
| Sample test markdown available | YES | Phase 0.4 (`DEFAULT_MARKDOWN`) |
| Unit tests for `getMetadataForWikiLink` | YES | Phase 0.3 (3 tests) |
| Unit tests for `getContent` | YES | Phase 0.3 (2 tests) |

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Recommendation**: Proceed with implementation. Consider the minor suggestions around data-driven tests and interface documentation, but they are not blocking.
