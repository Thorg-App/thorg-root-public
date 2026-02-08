# Implementation Review: Design Improve In Editor

## Summary

CSS-only changes across 5 files (1 new, 4 modified) to improve the WYSIWYG editor's visual polish. The implementation correctly addresses all 5 stated requirements: transclusion source pill underline removal, reduced nested transclusion padding, improved table design, refined add-row/column controls, and general editor polish (headings, inline code, links, blockquotes, lists, horizontal rules).

All 660 tests pass. No `!important` usage. No logic changes. This is a solid, low-risk styling improvement.

**Overall assessment: APPROVE with minor suggestions.**

---

## No CRITICAL Issues

No security, correctness, or data-loss issues found.

---

## IMPORTANT Issues

### 1. Semantic Variable Misuse -- `--thorg-table-border-color` used for non-table elements

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editorContent.css`

`--thorg-table-border-color` (value `#3b4252`) is used as:
- Inline code background (line 48)
- H1 heading bottom border (line 67)
- Horizontal rule color (line 134)

None of these are tables. This is a naming/semantic violation (Principle of Least Surprise). If someone changes `--thorg-table-border-color` to restyle tables, they will unintentionally change inline code backgrounds and heading borders.

**Suggestion:** Extract a general-purpose variable like `--thorg-editor-subtle-border` or `--thorg-editor-surface-dark` in `editor-variables.css`, then use it in both the table border definition and the non-table contexts. The table variable can reference it or be independent. The point is: headings and inline code should not be semantically coupled to "table border color."

### 2. `.ProseMirror code` selector applies to code blocks too, not just inline code

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editorContent.css`, line 47

The `code` element appears both inline (within paragraphs) and inside fenced code blocks (`<pre><code>`). The current selector `.ProseMirror code` will apply the background, border, padding, and border-radius to code inside `<pre>` elements as well, which can cause double-background and unwanted rounded corners on code block content.

**Suggestion:** Use `.ProseMirror :not(pre) > code` or add a reset rule `.ProseMirror pre code { background: none; border: none; padding: 0; border-radius: 0; font-size: inherit; }` to prevent the inline code styles from leaking into fenced code blocks.

---

## Suggestions

### 3. Hardcoded color values in `editorContent.css` reduce themeability

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editorContent.css`

Multiple hardcoded Nord hex values appear instead of CSS variables:
- `#eceff4` (H1 color, line 63) -- same value as `--thorg-table-header-color`
- `#e5e9f0` (H2 color, line 73) -- no variable exists
- `#d8dee9` (H3/H4 color, lines 82, 89) -- same value as `--thorg-editor-text-color`
- `#9aa5b4` (H5/H6/blockquote color, lines 96, 103, 125) -- no variable exists
- `#4c566a` (blockquote border, line 122) -- same value as `--thorg-editor-loading-color` / `--thorg-editor-transclusion-border`
- `rgba(136, 192, 208, 0.12)` (selected cell, line 40) -- `#88c0d0` is `--thorg-editor-link-color`
- `rgba(136, 192, 208, 0.3)` (link border, line 145) -- same
- `rgba(76, 86, 106, 0.5)` (inline code border, line 53) -- `#4c566a` expanded to rgba
- `rgba(59, 66, 82, 0.5)` (H2 border, line 76) -- `#3b4252` expanded to rgba

This is acceptable for a first pass, but for full themeability, these should ideally reference CSS variables. At minimum, colors already defined as variables (like `--thorg-editor-text-color` for `#d8dee9`) should be used instead of hardcoding the hex value again.

**Recommendation:** This is non-blocking for this PR, but consider a follow-up to introduce heading/blockquote-specific variables or use `color-mix` with existing variables for the alpha variants.

### 4. DRY opportunity: heading styles H3-H6

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editorContent.css`, lines 79-105

H3/H4 share identical `font-weight`, `color`. H5/H6 share identical `font-size`, `font-weight`, `color`, and `margin`. These could be grouped:

```css
.ProseMirror h3,
.ProseMirror h4 {
  font-weight: 600;
  color: #d8dee9;
}
```

Then only unique properties per heading. This is a minor DRY improvement -- 5 repeated `font-weight: 600` declarations across H2-H6.

### 5. `border-radius: 6px` hardcoded in table controls instead of using CSS variable

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/table-controls/tableControls.css`, lines 39, 45

The old code used `var(--thorg-editor-border-radius, 3px)`. The new code replaces it with hardcoded `6px`. This breaks the theming contract -- the variable exists specifically so host applications can override it. If the intent is a larger radius for table controls specifically, a new variable like `--thorg-table-control-border-radius: 6px` would be cleaner.

### 6. First-child heading selector could use `:first-child` alone

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editorContent.css`, lines 108-115

The selector listing all 6 heading levels can be simplified with `:is()`:
```css
.ProseMirror > :is(h1, h2, h3, h4, h5, h6):first-child {
  margin-top: 0;
}
```
Minor -- not blocking.

---

## Documentation Updates Needed

None required. The new `editorContent.css` file has a clear header comment explaining its purpose and scoping strategy.

---

## Verdict

**APPROVE with suggestions.** The two IMPORTANT items (semantic variable misuse and code block style leakage) should be addressed before or shortly after merge. The rest are optional improvements.
