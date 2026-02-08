# Playwright E2E Test Plan for thorg-wysiwyg-editor-ts

## Problem Understanding

### Goal
Add Playwright E2E tests to verify core editor behaviors in a real browser environment. These tests complement the existing unit tests (vitest) by validating user interactions that jsdom cannot reliably simulate (especially ProseMirror keyboard handling).

### Key Constraints
1. Tests must be deterministic (no flaky tests due to timing)
2. Playwright config uses port 5174 (separate from dev server 5173)
3. Screenshots save to `.ai_out/` for debugging (not committed)
4. Follow existing patterns from `e2e/mermaid-paste.spec.ts`
5. Use GIVEN/WHEN/THEN structure per project guidelines

### Assumptions
1. Dev server on port 5174 provides the DevBootstrapApp component
2. DevBootstrapApp contains sufficient test data (mermaid diagrams, wiki-links, tables, transclusions)
3. All tested features are already implemented and working - tests verify existing behavior

---

## High-Level Architecture

### Test File Organization

```
e2e/
  |- helpers/
  |    |- editor-helpers.ts       # Shared setup & utilities
  |
  |- mermaid-paste.spec.ts        # (existing)
  |- mermaid-interactions.spec.ts # NEW - entry/exit/newline tests
  |- wiki-link.spec.ts            # NEW - display, click, multi-vault
  |- table-navigation.spec.ts     # NEW - Tab/Shift+Tab navigation
```

### Helper Module (`helpers/editor-helpers.ts`)

Extract common setup from existing test into reusable helpers:

```typescript
// Common waits
async function waitForEditorReady(page: Page): Promise<void>;
async function waitForMermaidDiagram(page: Page): Promise<Locator>;
async function waitForWikiLink(page: Page, target?: string): Promise<Locator>;

// Mermaid helpers
async function enterMermaidEditMode(page: Page, method: 'toggle' | 'doubleclick'): Promise<Locator>;
async function getMermaidTextarea(page: Page): Promise<Locator>;

// Assertion helpers
async function expectEditorFocused(page: Page): Promise<void>;
async function expectMermaidInDiagramMode(locator: Locator): Promise<void>;
async function expectMermaidInCodeMode(locator: Locator): Promise<void>;
```

---

## Implementation Phases

### Phase 1: Extract Helpers (DRY Foundation)
**Goal**: Create shared utilities to avoid duplication across test files.

**Components Affected**:
- `e2e/helpers/editor-helpers.ts` (new)
- `e2e/mermaid-paste.spec.ts` (refactor to use helpers)

**Key Steps**:
1. Create `e2e/helpers/editor-helpers.ts` with common wait functions
2. Extract `waitForEditorReady`, `waitForMermaidDiagram` from existing test
3. Add mermaid-specific helpers: `enterMermaidEditMode`, `getMermaidTextarea`
4. Refactor `mermaid-paste.spec.ts` to import helpers
5. Run existing tests to verify refactor did not break anything

**Dependencies**: None

**Verification**: `npm run test:e2e` passes with existing tests

---

### Phase 2: Mermaid Entry Methods
**Goal**: Test all ways to enter mermaid edit mode.

**Components Affected**: `e2e/mermaid-interactions.spec.ts` (new)

**Test Cases**:

| ID | Description |
|----|-------------|
| M-E1 | GIVEN mermaid in diagram mode WHEN toggle button clicked THEN enters code mode |
| M-E2 | GIVEN mermaid in diagram mode WHEN double-clicked THEN enters code mode |
| M-E3 | GIVEN cursor at END of paragraph above mermaid WHEN ArrowDown pressed THEN enters code mode with cursor at END |
| M-E4 | GIVEN cursor at START of paragraph below mermaid WHEN ArrowUp pressed THEN enters code mode with cursor at START |
| M-E5 | GIVEN cursor in MIDDLE of paragraph above mermaid WHEN ArrowDown pressed THEN cursor moves normally (does NOT enter mermaid) |

**Key Steps**:
1. Create `e2e/mermaid-interactions.spec.ts`
2. Implement M-E1 and M-E2 (click-based entry)
3. Implement M-E3 and M-E4 (keyboard navigation entry)
4. Implement M-E5 (negative case - verify no false triggers)
5. Verify cursor position in textarea (start vs end) for keyboard entry

**Dependencies**: Phase 1 (helpers)

**Verification**: All M-E* tests pass

---

### Phase 3: Mermaid Exit Methods
**Goal**: Test all ways to exit mermaid edit mode.

**Components Affected**: `e2e/mermaid-interactions.spec.ts`

**Test Cases**:

| ID | Description |
|----|-------------|
| M-X1 | GIVEN mermaid in code mode WHEN toggle button clicked THEN exits to diagram mode |
| M-X2 | GIVEN mermaid in code mode WHEN Escape pressed THEN saves and exits to diagram mode |
| M-X3 | GIVEN mermaid in code mode WHEN Enter pressed (no modifiers) THEN saves, exits, ProseMirror cursor below |
| M-X4 | GIVEN mermaid in code mode, cursor on FIRST line WHEN ArrowUp pressed (no modifiers) THEN saves, exits, cursor above |
| M-X5 | GIVEN mermaid in code mode, cursor on LAST line WHEN ArrowDown pressed (no modifiers) THEN saves, exits, cursor below |
| M-X6 | GIVEN mermaid in code mode, cursor in MIDDLE line WHEN ArrowUp/Down pressed THEN cursor moves within textarea (no exit) |
| M-X7 | GIVEN mermaid in code mode WHEN clicking outside THEN saves and exits (blur) |

**Key Steps**:
1. Add exit test cases to `e2e/mermaid-interactions.spec.ts`
2. Implement M-X1, M-X2 (button/escape exit)
3. Implement M-X3 (Enter exits below)
4. Implement M-X4, M-X5, M-X6 (Arrow key boundary detection)
5. Implement M-X7 (blur handling)
6. For cursor position verification, check that ProseMirror editor is focused after exit

**Dependencies**: Phase 2 (entry tests as setup)

**Verification**: All M-X* tests pass

---

### Phase 4: Mermaid Newline Insertion
**Goal**: Test newline insertion shortcuts in code mode.

**Components Affected**: `e2e/mermaid-interactions.spec.ts`

**Test Cases**:

| ID | Description |
|----|-------------|
| M-N1 | GIVEN mermaid in code mode WHEN Ctrl+Enter pressed THEN newline inserted, stays in edit mode |
| M-N2 | GIVEN mermaid in code mode WHEN Cmd+Enter pressed (Mac) THEN newline inserted, stays in edit mode |
| M-N3 | GIVEN mermaid in code mode WHEN Shift+Enter pressed THEN newline inserted (browser default) |

**Key Steps**:
1. Add newline test cases to `e2e/mermaid-interactions.spec.ts`
2. Implement M-N1 with `Control+Enter`
3. Implement M-N2 with `Meta+Enter` (may need OS detection or skip on non-Mac)
4. Implement M-N3 with `Shift+Enter`
5. Verify textarea value contains newline at expected position

**Dependencies**: Phase 3 (need to be in code mode)

**Verification**: All M-N* tests pass

---

### Phase 5: Wiki Link Tests
**Goal**: Test wiki-link display and click behavior.

**Components Affected**: `e2e/wiki-link.spec.ts` (new)

**Test Cases**:

| ID | Description |
|----|-------------|
| W-D1 | GIVEN markdown with [[welcome]] WHEN rendered THEN wiki-link displays with resolved state |
| W-D2 | GIVEN markdown with [[does-not-exist]] WHEN rendered THEN wiki-link displays with broken state and "(create)" text |
| W-D3 | GIVEN markdown with [[features\|the features page]] WHEN rendered THEN alias text "the features page" shown |
| W-D4 | GIVEN markdown with [[shared-concept]] (multi-vault) WHEN rendered THEN superscript count badge shown |
| W-C1 | GIVEN resolved wiki-link WHEN clicked THEN onWikiLinkClick callback fires (verify via console/URL change) |
| W-C2 | GIVEN multi-vault wiki-link WHEN clicked THEN dropdown selector appears |
| W-C3 | GIVEN multi-vault dropdown open WHEN item clicked THEN navigates to selected note |

**Key Steps**:
1. Create `e2e/wiki-link.spec.ts`
2. Implement display tests (W-D1 through W-D4)
3. Implement click tests (W-C1 through W-C3)
4. Use DevBootstrapApp's existing markdown which has all these cases

**Dependencies**: Phase 1 (helpers)

**Verification**: All W-* tests pass

---

### Phase 6: Table Navigation Tests (MEDIUM PRIORITY)
**Goal**: Test keyboard navigation within tables.

**Components Affected**: `e2e/table-navigation.spec.ts` (new)

**Test Cases**:

| ID | Description |
|----|-------------|
| T-N1 | GIVEN cursor in table cell WHEN Tab pressed THEN cursor moves to next cell |
| T-N2 | GIVEN cursor in last cell of row WHEN Tab pressed THEN cursor moves to first cell of next row |
| T-N3 | GIVEN cursor in table cell WHEN Shift+Tab pressed THEN cursor moves to previous cell |
| T-N4 | GIVEN cursor in first cell of table WHEN Shift+Tab pressed THEN cursor exits table (or stays at first cell) |

**Key Steps**:
1. Create `e2e/table-navigation.spec.ts`
2. Implement T-N1 through T-N4
3. DevBootstrapApp already has table content to test against

**Dependencies**: Phase 1 (helpers)

**Verification**: All T-* tests pass

---

## Technical Considerations

### Critical: Wait Strategies

**Problem**: ProseMirror and React rendering are async. Tests must wait for:
1. Milkdown editor to initialize (`.milkdown` selector)
2. Mermaid diagrams to render (`.mermaidDiagram` selector)
3. Wiki-links to resolve (`.wikiLink.resolved` or `.wikiLink.broken`)

**Solution**: Use `page.waitForSelector()` with appropriate timeouts:
```typescript
// Wait for editor
await page.waitForSelector('.milkdown', { timeout: 10000 });

// Wait for specific mermaid
await page.waitForSelector('.mermaidDiagram', { timeout: 10000 });

// Wait for wiki-link resolution
await page.waitForSelector('.wikiLink.resolved, .wikiLink.broken', { timeout: 5000 });
```

### Critical: Keyboard Event Handling

**Problem**: ProseMirror intercepts keyboard events. Simple `page.keyboard.press()` may not trigger expected behavior if editor is not focused.

**Solution**: Always ensure focus before keyboard interactions:
```typescript
// Focus the editor before keyboard navigation
await page.locator('.milkdown [role="textbox"]').focus();
await page.keyboard.press('ArrowDown');
```

### Mermaid Cursor Position Verification

To verify cursor position in mermaid textarea:
```typescript
const textarea = page.locator('.mermaidDiagramTextarea');
const selectionStart = await textarea.evaluate((el: HTMLTextAreaElement) => el.selectionStart);
const value = await textarea.inputValue();
const isAtStart = selectionStart === 0;
const isAtEnd = selectionStart === value.length;
```

### Platform-Specific Keys

| Action | Windows/Linux | Mac |
|--------|--------------|-----|
| Newline in mermaid | `Control+Enter` | `Meta+Enter` |
| Select all | `Control+a` | `Meta+a` |
| Paste | `Control+v` | `Meta+v` |

Use `page.keyboard.press('Control+Enter')` or `Meta+Enter` based on test context. For cross-platform, consider:
```typescript
const modifier = process.platform === 'darwin' ? 'Meta' : 'Control';
await page.keyboard.press(`${modifier}+Enter`);
```

---

## Testing Strategy

### Prioritization (Pareto: 80/20)

**HIGH VALUE (implement first)**:
1. Mermaid keyboard entry/exit (M-E3, M-E4, M-X3, M-X4, M-X5) - These are the most complex interactions and most likely to regress
2. Wiki-link display states (W-D1, W-D2) - Core functionality validation

**MEDIUM VALUE**:
3. Click-based mermaid entry/exit (M-E1, M-E2, M-X1, M-X2) - Simpler but still valuable
4. Wiki-link clicks (W-C1, W-C2, W-C3) - Integration with navigation
5. Table navigation (T-N*) - Common editor operation

**LOWER VALUE (defer if time constrained)**:
6. Newline shortcuts (M-N*) - Edge cases, less frequently used
7. Negative cases (M-E5, M-X6) - Important but secondary

### Determinism Guidelines

1. **Always wait for state** before asserting - no `waitForTimeout` blind delays
2. **Use specific selectors** - class names with state indicators (`.resolved`, `.code`, `.diagram`)
3. **Isolate test state** - each test starts fresh (page reload in beforeEach)
4. **Avoid animation timing** - wait for final state, not transitions

### Screenshot Strategy

Save screenshots to `.ai_out/` for debugging failures:
```typescript
await page.screenshot({
  path: '.ai_out/screenshots/mermaid-entry-arrowdown.png',
  fullPage: true
});
```

DO NOT commit screenshots - they're for local debugging only.

---

## Acceptance Criteria

### Phase 1 Complete When:
- [x] `e2e/helpers/editor-helpers.ts` exists with documented exports
- [x] `mermaid-paste.spec.ts` refactored to use helpers
- [x] `npm run test:e2e` passes

### Phase 2 Complete When:
- [x] All M-E* tests pass
- [x] Keyboard navigation tests verify cursor position

### Phase 3 Complete When:
- [x] All M-X* tests pass
- [x] Exit tests verify ProseMirror focus returns correctly

### Phase 4 Complete When:
- [x] All M-N* tests pass (or documented skip for platform-specific)

### Phase 5 Complete When:
- [x] All W-* tests pass
- [x] Multi-vault dropdown behavior verified

### Phase 6 Complete When:
- [x] All T-* tests pass

---

## Open Questions / Decisions Needed

### Q1: Mac-specific keyboard shortcuts
**Question**: How should we handle `Cmd+Enter` on non-Mac CI runners?
**Options**:
1. Skip Mac-specific tests when not on macOS
2. Use `Meta+Enter` which Playwright maps correctly regardless of OS
3. Test both `Control+Enter` and `Meta+Enter` in same test

**Recommendation**: Option 2 - Playwright's `Meta` modifier works cross-platform.

### Q2: Transclusion tests
**Question**: Should we add transclusion E2E tests?
**Context**: Task mentions "LOWER PRIORITY" for transclusion. Unit tests exist.

**Recommendation**: Defer to future phase. Transclusion rendering is complex and less interaction-dependent than mermaid/wiki-links.

### Q3: Screenshot baseline comparison
**Question**: Should we add visual regression testing?
**Context**: Playwright supports screenshot comparison with `toHaveScreenshot()`.

**Recommendation**: Not for initial implementation. Keep tests behavior-focused. Visual regression adds maintenance burden and flakiness risk.

---

## Summary

This plan adds 20+ E2E test cases across 4 new test files, with a shared helper module. The implementation follows Pareto principle - focusing on high-value keyboard navigation tests first, which are the primary reason E2E tests are needed (jsdom cannot simulate ProseMirror keyboard handling).

Estimated effort: 4-6 hours for full implementation, or 2-3 hours for Phase 1-3 (highest value tests).
