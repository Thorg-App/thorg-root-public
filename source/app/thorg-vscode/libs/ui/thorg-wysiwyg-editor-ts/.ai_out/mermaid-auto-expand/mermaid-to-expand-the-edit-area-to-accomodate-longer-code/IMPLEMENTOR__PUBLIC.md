# Mermaid Auto-Expand Implementation Complete

## Summary

Implemented CSS-based auto-expansion for mermaid edit mode textarea. The textarea now automatically expands to show all code without internal scrollbar, while maintaining a minimum height floor of 180px.

## Changes Made

### 1. CSS Changes (`src/internal/plugins/mermaid/mermaidDiagram.css`)

Added `field-sizing: content` to `.mermaidDiagramTextarea` for native auto-sizing (Chrome 123+, VSCode uses Chromium). Removed `resize: vertical` as it's redundant with auto-sizing.

```css
.mermaidDiagramTextarea {
  /* ... existing styles ... */

  /* Auto-expand to fit content (Chrome 123+, VSCode uses Chromium) */
  field-sizing: content;

  /* Minimum height floor */
  min-height: 180px;
}
```

### 2. Test Helpers (`e2e/helpers/editor-helpers.ts`)

Added three helper functions for height measurement:
- `getMermaidTextareaHeight(textarea: Locator): Promise<number>` - Returns computed height in pixels
- `getMermaidContainerHeight(mermaid: Locator): Promise<number>` - Returns container height
- `isMermaidTextareaScrollable(textarea: Locator): Promise<boolean>` - Checks for internal scrollbar

### 3. E2E Tests (`e2e/mermaid-interactions.spec.ts`)

Added new `Mermaid Auto-Expand` describe block with three tests:
- **M-AE1**: Long mermaid code expands textarea without internal scrollbar
- **M-AE2**: Exiting edit mode restores container to natural diagram height
- **M-AE3**: Small mermaid code maintains minimum height (180px floor)

## Test Results

All 18 mermaid E2E tests passed (2 skipped tests were pre-existing):
- 15 existing tests: All passed
- 3 new auto-expand tests: All passed

## Implementation Decisions

1. **CSS-only approach**: Used `field-sizing: content` instead of JavaScript resize logic. VSCode webview uses Chromium which supports this property (Chrome 123+, March 2024).

2. **No JavaScript fallback**: Deferred per plan - VSCode is the primary target and it uses Chromium.

3. **Removed `resize: vertical`**: Redundant with auto-sizing. The textarea naturally resizes to content.

## Acceptance Criteria Verification

- [x] AC-1: Textarea auto-expands to show all mermaid code without internal scrollbar (M-AE1)
- [x] AC-2: Minimum height of 180px is preserved for small/empty code (M-AE3)
- [x] AC-3: Exiting edit mode returns container to SVG's natural height (M-AE2)
- [x] AC-4: Playwright E2E tests verify all three behaviors pass
- [x] AC-5: No regression in existing mermaid interaction tests

## Files Modified

| File | Description |
|------|-------------|
| `src/internal/plugins/mermaid/mermaidDiagram.css` | Added `field-sizing: content`, removed `resize: vertical` |
| `e2e/helpers/editor-helpers.ts` | Added height measurement helpers |
| `e2e/mermaid-interactions.spec.ts` | Added `Mermaid Auto-Expand` test block |
