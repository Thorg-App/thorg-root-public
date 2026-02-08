# DRY Analysis for E2E Tests

## Summary

**DRY violations identified and fixed: 2**

The E2E test files were mostly well-structured with good use of helpers. I identified and fixed two knowledge duplication issues.

## Analysis

### Files Analyzed

1. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/helpers/editor-helpers.ts`
2. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/mermaid-interactions.spec.ts`
3. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/mermaid-paste.spec.ts`

---

## Violation 1: CSS Selector for Mermaid Diagram Content

### Issue

The CSS selector `.mermaidDiagramContent` was used directly in test code rather than through a helper function, while similar selectors (`.mermaidDiagramTextarea`, `.mermaidDiagramToggle`) were already abstracted.

**Knowledge duplication**: The selector appeared in:
- `enterMermaidEditMode()` in `editor-helpers.ts` (line 86)
- `M-E2` test in `mermaid-interactions.spec.ts` (line 56)

### Why it's DRY violation

If the CSS class name changes, both locations would need updating. This represents the same knowledge: "how to locate the mermaid diagram content area".

### Fix Applied

Added `getMermaidDiagramContent()` helper to `editor-helpers.ts`:

```typescript
/**
 * Gets the mermaid diagram content locator (the rendered SVG area).
 */
export function getMermaidDiagramContent(mermaidLocator: Locator): Locator {
  return mermaidLocator.locator('.mermaidDiagramContent');
}
```

Updated both usages to use this helper.

---

## Violation 2: Newline Counting Logic

### Issue

The newline counting pattern was duplicated across three tests (M-N1, M-N2, M-N3):

```typescript
// BEFORE (repeated 3 times)
const initialValue = await textarea.inputValue();
const initialNewlineCount = (initialValue.match(/\n/g) || []).length;
// ... action ...
const newValue = await textarea.inputValue();
const newNewlineCount = (newValue.match(/\n/g) || []).length;
expect(newNewlineCount).toBe(initialNewlineCount + 1);
```

### Why it's DRY violation

This is knowledge duplication - "how to count newlines in a textarea". If we needed to change how newlines are counted (e.g., handle `\r\n` on Windows), all three tests would need updating.

**Key question**: Would this code change together or separately?
**Answer**: Together - if the counting logic changes, all tests using it should change.

### Fix Applied

Added `countTextareaNewlines()` helper to `editor-helpers.ts`:

```typescript
/**
 * Counts the number of newlines in a textarea's content.
 * Useful for verifying newline insertion behavior.
 */
export async function countTextareaNewlines(textarea: Locator): Promise<number> {
  const value = await textarea.inputValue();
  return (value.match(/\n/g) || []).length;
}
```

Updated all three newline tests to use this helper:

```typescript
// AFTER
const initialNewlineCount = await countTextareaNewlines(textarea);
// ... action ...
const newNewlineCount = await countTextareaNewlines(textarea);
expect(newNewlineCount).toBe(initialNewlineCount + 1);
```

---

## Considered but NOT Fixed

### Identical `beforeEach` Blocks

Both spec files have similar `beforeEach` blocks:

```typescript
test.beforeEach(async ({ page }) => {
  await page.goto('/');
  await waitForEditorReady(page);
  await waitForMermaidDiagram(page);
});
```

**Decision: NOT a DRY violation**

1. **Different knowledge**: Each test file's setup represents "what THIS test suite needs" - even if currently identical, they could diverge independently.

2. **KISS trumps DRY here**: Creating a shared fixture or setup abstraction would:
   - Add indirection that makes tests harder to read
   - Couple unrelated test files together
   - Violate the 80/20 rule (minimal value for added complexity)

3. **Playwright patterns**: Keeping `beforeEach` in each file is idiomatic Playwright - it makes each test file self-contained.

---

## Test Verification

All 15 passing tests continue to pass after changes:

```
Running 17 tests using 1 worker
  2 skipped
  15 passed (11.4s)
```

---

## Files Modified

1. **`e2e/helpers/editor-helpers.ts`**
   - Added `getMermaidDiagramContent()` helper function
   - Added `countTextareaNewlines()` helper function
   - Updated `enterMermaidEditMode()` to use `getMermaidDiagramContent()`

2. **`e2e/mermaid-interactions.spec.ts`**
   - Added imports for new helpers
   - Updated M-E2 test to use `getMermaidDiagramContent()`
   - Updated M-N1, M-N2, M-N3 tests to use `countTextareaNewlines()`

---

## Phase 5-6 Analysis (Wiki-Link & Table Tests)

### Files Analyzed

1. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/wiki-link.spec.ts`
2. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/table-navigation.spec.ts`
3. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/e2e/helpers/editor-helpers.ts` (new wiki-link and table helpers)

### Result

**No additional DRY violations detected in Phase 5-6 tests.**

### Analysis Details

#### 1. Wiki-Link Selectors (wiki-link.spec.ts)

Selectors like `.wikiLink.resolved`, `.wikiLink.broken`, `.wikiLinkMultiCount` appear only in the wiki-link test file. They are NOT candidates for extraction because:

- They represent **test-specific assertions**, not reusable interaction patterns
- They would change together if wiki-link implementation changes
- Extracting them would obscure test intent without adding value

#### 2. Helper Functions (editor-helpers.ts)

The new helpers are well-organized:

- **Wait helpers**: `waitForWikiLinksResolved`, `waitForTable` - properly centralized
- **Interaction helpers**: `getWikiLinkByDisplayText`, `clickTableCell`, `getFocusedCellPosition` - reusable patterns
- **Utility helpers**: `getCurrentNoteTitle` - shared across tests needing navigation verification

#### 3. beforeEach Patterns

Each test file has different initialization needs:
- Wiki-link tests need `waitForWikiLinksResolved`
- Table tests need `waitForTable`
- Mermaid tests need `waitForMermaidDiagram`

This is **NOT a DRY violation** - the common `goto` + `waitForEditorReady` is unavoidable test setup, and extracting would add indirection without reducing knowledge duplication.

### Key DRY Principle Applied

> "Is code that is duplicated going to change together or separately?"

- **Helpers** (change together): Properly extracted to `editor-helpers.ts`
- **Test assertions** (change separately): Correctly kept inline in each test file
- **CSS selectors** (file-scoped): Each feature owns its selectors
