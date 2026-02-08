# DRY Analysis: Editor Styling CSS Files

## Scope

Analyzed the following files for knowledge duplication:

1. `src/internal/styling/editor-variables.css` -- CSS custom property definitions (single source of truth)
2. `src/internal/styling/editorContent.css` -- ProseMirror content styling (tables, headings, code, etc.)
3. `src/internal/styling/index.css` -- Styling entry point
4. `src/internal/plugins/standard-transclusion/standardTransclusion.css` -- Transclusion component styling
5. `src/internal/plugins/table-controls/tableControls.css` -- Table add row/column controls

## Violation Found and Fixed

### Duplicated default values as CSS `var()` fallbacks in `tableControls.css`

**File:** `src/internal/plugins/table-controls/tableControls.css`

**Problem:** Every `var()` call in `tableControls.css` included a hardcoded fallback value that duplicated the authoritative definition in `editor-variables.css`. For example:

```css
/* BEFORE (tableControls.css) -- duplicates knowledge from editor-variables.css */
background: color-mix(in srgb, var(--thorg-table-control-color, #88c0d0) 15%, transparent);
transition: background var(--thorg-editor-transition-duration, 150ms);
height: var(--thorg-table-control-size, 20px);
```

The fallback values (`#88c0d0`, `150ms`, `20px`, etc.) are exact copies of the values defined in `editor-variables.css` on `:root`. There were **22 instances** of this across 8 different CSS variables.

**Why this is knowledge duplication:** If any default value changes in `editor-variables.css`, the fallbacks in `tableControls.css` would need to change in lockstep -- they represent the same knowledge (the canonical default for each variable). The sibling CSS files (`editorContent.css`, `standardTransclusion.css`) correctly reference variables without fallbacks, confirming the architectural intent: `editor-variables.css` on `:root` is the single source of truth.

**Fix applied:** Removed all inline fallback values from `var()` calls in `tableControls.css`, making it consistent with the other CSS files:

```css
/* AFTER -- single source of truth in editor-variables.css */
background: color-mix(in srgb, var(--thorg-table-control-color) 15%, transparent);
transition: background var(--thorg-editor-transition-duration);
height: var(--thorg-table-control-size);
```

## Patterns Examined -- No Violations

### Heading `font-weight: 600` repeated across h2-h6

Each heading level is an independent selector with its own typography. If h3 needed `font-weight: 500` for a design change, it would change independently of h4. This is different knowledge per heading level, not duplication.

### `color-mix(in srgb, ...)` used across multiple files

Each usage computes a different visual effect (different base colors, different percentages, different contexts). These are independent visual decisions, not the same knowledge.

### CSS variable references across files

All files reference `--thorg-editor-*` variables from `editor-variables.css`. This is the correct pattern -- the variables file is the single source of truth, and consumers reference (not redefine) those variables.

## Verification

- TypeScript compilation: PASS
- All 660 tests across 42 test files: PASS
