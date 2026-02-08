# Plan Review: Playwright E2E Test Plan

## Executive Summary

The plan is **well-structured** and follows PARETO principles appropriately. It correctly identifies that keyboard navigation tests are the highest value (jsdom cannot simulate ProseMirror keyboard handling). However, there are **three blocking issues**: (1) problematic use of `waitForTimeout`, (2) some wiki-link test cases assume features not present in DevBootstrapApp, and (3) the plan misses testing the actual mermaid code/diagram mode state classes. Overall, the plan is solid and needs minor revisions before implementation.

---

## Critical Issues (BLOCKERS)

### 1. Use of `waitForTimeout` violates determinism guidelines

**Issue**: The existing `mermaid-paste.spec.ts` uses `await page.waitForTimeout(100)` in 3 places. The plan acknowledges "no blind delays" in guidelines but doesn't address refactoring these.

**Impact**: Flaky tests on slow CI runners. Violates deep memory `dont_use_blind_delays.md`.

**Recommendation**: Phase 1 helper extraction MUST replace these with proper wait conditions:
```typescript
// Instead of: await page.waitForTimeout(100);
// Use: await expect(textarea).toHaveValue(/PASTED_TEXT_HERE/);
```

### 2. Wiki-link test cases W-D3, W-C2, W-C3 make invalid assumptions

**Issue**: Test cases reference behaviors not implemented in DevBootstrapApp:
- **W-D3**: `[[features|the features page]]` alias - DevBootstrapApp DOES have this (line 124), but the selector `.wikiLink.resolved` assumes immediate resolution. Resolution is async.
- **W-C2, W-C3**: Multi-vault dropdown testing assumes clicking opens a dropdown. Need to verify this UI exists in WikiLinkView.

**Impact**: Tests will fail if features don't exist or work differently than expected.

**Recommendation**:
- For W-D* tests: Add explicit wait for state class (`.wikiLink.resolved` or `.wikiLink.broken`)
- For W-C2, W-C3: Verify WikiLinkView actually renders a dropdown for multi-note cases before implementing

### 3. Missing state class verification in Technical Considerations

**Issue**: The plan mentions selectors like `.mermaidDiagram` but doesn't address the actual state classes used by the component. The mermaid component uses dynamic classes like `mermaidDiagram diagram rendered` or `mermaidDiagram code rendered`.

**Impact**: Tests may target wrong state or not verify state transitions correctly.

**Recommendation**: Update helper signatures to use state-aware selectors:
```typescript
// Instead of just waiting for .mermaidDiagram
async function waitForMermaidInDiagramMode(page: Page): Promise<Locator> {
  return page.locator('.mermaidDiagram.diagram');
}
async function waitForMermaidInCodeMode(page: Page): Promise<Locator> {
  return page.locator('.mermaidDiagram.code');
}
```

---

## Major Concerns

### 1. Test M-E3, M-E4, M-E5 cursor position assumptions

**Concern**: The tests assume specific cursor position behavior when navigating into mermaid. The plan says "cursor at END" or "cursor at START" but doesn't specify how to set up the cursor position in the paragraph above/below.

**Why**: Without precise cursor setup, these tests may be flaky or test the wrong scenario.

**Suggestion**: Add specific setup steps:
```typescript
// M-E3 setup: cursor at END of paragraph above mermaid
const paragraph = page.locator('p:has-text("Flowchart")').first();
await paragraph.click({ position: { x: 999, y: 10 } }); // click at right edge
// Or: await page.keyboard.press('End');
```

### 2. Phase 5 Wiki-Link tests depend on async resolution timing

**Concern**: Wiki-link resolution is async (as seen in `WikiLinkView.tsx` state machine: `loading -> resolved | broken | error`). Tests that check display immediately after render may see "loading" state.

**Why**: Race conditions between test assertions and async resolution.

**Suggestion**: All W-D* tests should explicitly wait for non-loading state:
```typescript
await page.waitForSelector('.wikiLink:not(.loading)', { timeout: 5000 });
```

### 3. No cleanup between tests mentioned

**Concern**: Mermaid edit mode state may persist between tests if page is not reloaded.

**Why**: Tests assume fresh state but `beforeEach` only shows `page.goto('/')` without explicit reload guarantee.

**Suggestion**: Confirm `page.goto('/')` resets React state (it should), or add explicit verification that mermaid starts in diagram mode.

---

## Simplification Opportunities (PARETO)

### 1. Combine M-E1 and M-E2 into single parameterized test

**Current**: Two separate tests for toggle button click vs double-click entry.

**Simpler**: Single data-driven test with entry method as parameter.
```typescript
test.describe.each([
  { method: 'toggle', action: 'click toggle button' },
  { method: 'doubleclick', action: 'double-click diagram' },
])('$action', ({ method }) => { ... });
```

**Value**: Reduces test code by ~30%, same coverage.

### 2. Defer M-N2 (Cmd+Enter on Mac) entirely

**Current**: Plan discusses platform detection for `Meta+Enter`.

**Simpler**: Skip Mac-specific test entirely. `Ctrl+Enter` covers the behavior on CI (Linux). Mac users are unlikely to use Ctrl+Enter, but the feature works identically.

**Value**: Avoids cross-platform complexity. Can add later if regression found.

### 3. Skip T-N4 edge case (Shift+Tab at first cell)

**Current**: Tests what happens at table boundaries.

**Simpler**: T-N1, T-N2, T-N3 cover the core navigation. T-N4 is a true edge case.

**Value**: 3 table tests deliver 90% confidence vs 4.

---

## Minor Suggestions

1. **Screenshot path**: Use relative paths from test file, not hardcoded `.ai_out/fix-paste-mermaid/...` paths inherited from original test. Suggest `.ai_out/screenshots/{test-name}/`.

2. **Test file naming**: Consider `mermaid-keyboard.spec.ts` instead of `mermaid-interactions.spec.ts` since it focuses on keyboard entry/exit (interactions is vague).

3. **Error case tests**: No tests for invalid mermaid syntax error rendering. DevBootstrapApp has an error case (line 98-101). Low priority but worth noting.

4. **M-X7 blur test**: "clicking outside" is vague. Specify where (another paragraph? the raw editor panel?). Blur can be triggered differently.

---

## Strengths

1. **Correct prioritization**: Keyboard navigation tests (M-E3, M-E4, M-X3, M-X4, M-X5) are correctly identified as highest value. These are exactly what jsdom cannot test.

2. **Good helper abstraction**: The proposed `editor-helpers.ts` structure properly follows DRY. Extracting `waitForEditorReady`, `enterMermaidEditMode` etc. is the right approach.

3. **Thorough test case coverage**: The test matrix is comprehensive. 20+ test cases covering entry, exit, newlines, wiki-links, and tables is appropriate scope.

4. **Clear acceptance criteria**: Each phase has specific, measurable completion criteria with checkbox lists.

5. **Proper use of existing patterns**: Plan correctly references existing `mermaid-paste.spec.ts` as the pattern to follow and builds on it.

6. **Cursor position verification approach**: The technical consideration for checking `selectionStart` is correct and shows understanding of textarea mechanics.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Conditions for approval**:
1. Address the `waitForTimeout` removal in Phase 1 (MUST)
2. Add explicit wait-for-state-class to wiki-link and mermaid tests (MUST)
3. Verify W-C2, W-C3 multi-vault dropdown exists before committing to those tests (SHOULD)

The plan is fundamentally sound. The issues identified are refinements, not redesigns. Proceed with Phase 1 implementation after acknowledging these points.
