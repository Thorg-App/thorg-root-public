# IMPLEMENTOR PRIVATE - Design Improve In Editor

## State
All 5 original phases implemented and verified. Review feedback round 2 addressed (5 of 6 suggestions applied, 1 rejected). Tests pass (660/660). Build has pre-existing failure unrelated to CSS changes.

## Files Modified
1. `src/internal/styling/editor-variables.css` - Added semantic variables: `--thorg-editor-surface-dark`, `--thorg-editor-text-muted`, `--thorg-editor-heading-bright`, `--thorg-editor-heading-secondary`, `--thorg-table-control-border-radius`. Updated file header comment.
2. `src/internal/styling/editorContent.css` - NEW: Comprehensive editor content styles. All hardcoded hex replaced with CSS variables. Inline code selector narrowed to `:not(pre) > code`. Added `pre code` reset. First-child heading selector uses `:is()`. All rgba() replaced with `color-mix()`.
3. `src/internal/styling/index.css` - Added import for editorContent.css
4. `src/internal/plugins/standard-transclusion/standardTransclusion.css` - Fixed underline, reduced nested padding
5. `src/internal/plugins/table-controls/tableControls.css` - Refined controls; hardcoded `6px` replaced with `var(--thorg-table-control-border-radius, 6px)`

## Known Issues
- `npm run build` fails due to pre-existing issue: `ConsoleOutFactory` not exported from `asgard-core-shared-ts` (used in `DevBootstrapApp.tsx`). This is NOT caused by these changes.

## Review Feedback Decisions
- Issue 1 (semantic variable): Created `--thorg-editor-surface-dark` rather than `--thorg-editor-subtle-border` because the variable is used for both surfaces (inline code bg) and borders (H1, HR), making "surface-dark" more accurate than "subtle-border".
- Issue 2 (code block leak): Used dual approach -- narrowed primary selector AND added reset rule for maximum safety.
- Issue 3 (hardcoded hex): Replaced ALL hardcoded values including rgba() with color-mix() for full themeability.
- Issue 4 (DRY H3-H6): Rejected per instructions -- self-contained declarations preferred.
- Issue 5 (table border-radius): Applied as suggested with fallback value.
- Issue 6 (`:is()` selector): Applied as suggested.

## Design Decisions
- Used `a.standardTransclusionSourcePill` with all link pseudo-classes rather than `!important` for the underline fix - follows CSS specificity best practices.
- Used `color-mix()` for translucent backgrounds rather than `rgba()` - allows the color to derive from the CSS variable, keeping it DRY and themeable.
- Scoped all content styles under `.ProseMirror` to avoid leaking into other UI elements.
- Excluded wiki-links and source pills from the generic link styles using `:not()` selectors.
- Named variable `--thorg-editor-surface-dark` (not `--thorg-editor-subtle-border`) because it's used as both background and border color.
