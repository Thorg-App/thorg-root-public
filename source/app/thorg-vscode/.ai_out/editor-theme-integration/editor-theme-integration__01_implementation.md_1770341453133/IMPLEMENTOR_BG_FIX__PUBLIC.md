# Editor Background Fix -- Public Summary

## Problem

The `useEditorThemeVariables` hook correctly sets `--thorg-editor-background` to `#ffffff` (light) or `#2e3440` (dark) on `:root`, but nothing was consuming this variable for the actual editor background. The `.ProseMirror`, `.milkdown`, and `.milkdown .editor` elements all had `background-color: rgba(0, 0, 0, 0)` (transparent), so toggling the theme had no visible effect on the editor surface.

Additionally, the dev bootstrap app's root CSS (`src/index.css`) hardcoded `background-color: #242424` and used `@media (prefers-color-scheme: light)` for light mode -- neither of which responded to the programmatic theme toggle in `DevBootstrapApp`.

## What Was Done

### 1. Primary Fix: Editor Container Background (production-relevant)

**File:** `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/index.css`

Added a `.milkdown` rule that applies `background-color: var(--thorg-editor-background)`. This is the Milkdown editor container element, and it is the correct place because:
- It is the outermost editor-owned element
- The CSS variable is already being set on `:root` by `useEditorThemeVariables`
- The rule lives in the styling entry point alongside other editor content styles

### 2. Secondary Fix: Dev App Page Background (dev-only convenience)

**File:** `libs/ui/thorg-wysiwyg-editor-ts/src/index.css`

- Replaced hardcoded `background-color: #242424` with `var(--thorg-editor-background)` so the page background responds to the theme toggle
- Removed the `background-color: #ffffff` override in the `@media (prefers-color-scheme: light)` block (the variable handles it)

## Files Modified

| File | Change |
|------|--------|
| `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/index.css` | Added `.milkdown { background-color: var(--thorg-editor-background); }` |
| `libs/ui/thorg-wysiwyg-editor-ts/src/index.css` | Replaced hardcoded background with CSS variable; removed conflicting media query override |

## Verification

- Compilation: PASSED (`./compile.sh`)
- Tests: PASSED (846/846 tests, 33 test files)
- Commit: `8bafed9aa` -- "Apply --thorg-editor-background to editor container and dev app"
