# IMPLEMENTOR PUBLIC - Design Improve In Editor

## Summary

Implemented comprehensive styling improvements for the WYSIWYG markdown editor to achieve a more modern, polished dark-theme appearance. All changes are CSS-only with no logic modifications.

## Review Feedback Addressed (Round 2)

### IMPORTANT Issue 1: Semantic variable misuse - FIXED
Extracted `--thorg-editor-surface-dark: #3b4252` (Nord1) in `editor-variables.css` as a general-purpose surface/border variable. Non-table contexts (inline code background, H1 border, HR border) now reference this instead of `--thorg-table-border-color`. Table variables remain independent with the same color value but different semantic meaning.

### IMPORTANT Issue 2: `.ProseMirror code` leaking into code blocks - FIXED
Changed inline code selector from `.ProseMirror code` to `.ProseMirror :not(pre) > code` (more precise). Also added a `.ProseMirror pre code` reset rule as a safety net to prevent any style leakage into fenced code blocks.

### Suggestion 3: Hardcoded hex replaced with CSS variables - FIXED
Added new semantic CSS variables and replaced all hardcoded hex values:
- `--thorg-editor-heading-bright: #eceff4` (Nord6) for H1
- `--thorg-editor-heading-secondary: #e5e9f0` (Nord5) for H2
- `--thorg-editor-text-muted: #9aa5b4` for H5, H6, blockquotes
- H3/H4 now use existing `--thorg-editor-text-color` instead of hardcoded `#d8dee9`
- Blockquote border now uses existing `--thorg-editor-transclusion-border`
- All `rgba()` values replaced with `color-mix()` referencing CSS variables for themeability

### Suggestion 4: DRY grouping H3-H6 font-weight - REJECTED
Keeping each heading declaration self-contained is clearer for scanning/maintenance. The repetition is minimal and acceptable.

### Suggestion 5: Table controls border-radius - FIXED
Added `--thorg-table-control-border-radius: 6px` variable in `editor-variables.css`. Table control CSS now references `var(--thorg-table-control-border-radius, 6px)`.

### Suggestion 6: First-child heading selector simplified - FIXED
Replaced 6-line selector with `.ProseMirror > :is(h1, h2, h3, h4, h5, h6):first-child`.

## Changes Made

### 1. CSS Variables (`src/internal/styling/editor-variables.css`)
Added semantic variables for editor content styling:
- Base colors: `--thorg-editor-text-muted`, `--thorg-editor-surface-dark`
- Heading colors: `--thorg-editor-heading-bright`, `--thorg-editor-heading-secondary`
- Table controls: `--thorg-table-control-border-radius`
- Table content: `--thorg-table-border-color`, `--thorg-table-header-bg`, `--thorg-table-header-color`, `--thorg-table-header-weight`, `--thorg-table-cell-padding-*`, `--thorg-table-row-hover-bg`

### 2. Editor Content Styles (`src/internal/styling/editorContent.css`) - NEW FILE
Comprehensive `.ProseMirror`-scoped styles for tables, inline code, headings, blockquotes, horizontal rules, links, and lists. All colors reference CSS variables for full themeability.

### 3. Transclusion Fixes (`src/internal/plugins/standard-transclusion/standardTransclusion.css`)
Source pill underline removal and reduced nested transclusion padding.

### 4. Table Controls Refinement (`src/internal/plugins/table-controls/tableControls.css`)
Translucent bar backgrounds via `color-mix`, variable-based border-radius, dark-theme plus button.

### 5. CSS Import (`src/internal/styling/index.css`)
Added `@import './editorContent.css'` to load the new styles automatically.

## Verification
- All 660 tests across 42 test files: PASS
- Build (`vite build`): Pre-existing failure unrelated to these changes (missing `ConsoleOutFactory` export in `asgard-core-shared-ts` dev file)

## No Deviations
All changes followed the implementation plan and reviewer feedback.
