# Theme Flexibility Extension: Follow-Up Work

Created after the theme flexibility implementation (Phase 02 migration).
Items NOT done during implementation that need follow-up.

---

## HIGH PRIORITY

### 1. Migrate wikiLink.css & mermaidDiagram.css off legacy transclusion variables

**What**: These files still consume legacy transclusion CSS variables that are semantically wrong:
- `--thorg-editor-transclusion-border`
- `--thorg-editor-transclusion-background`
- `--thorg-editor-transclusion-header-background`

**Files**:
- `wikiLink.css` (2 usages)
- `mermaidDiagram.css` (8 usages)

**Why**: These are NOT transclusion-specific; they describe general element borders/backgrounds.
Coupling prevents clean removal of legacy fields from `EditorTransclusionTheme`.

**Approach**: Create dedicated per-component variables (e.g., `--thorg-wiki-link-*`, `--thorg-mermaid-*`)
or shared `--thorg-editor-element-*` variables. After migration, remove legacy fields:
- `EditorTransclusionTheme`: `borderColor`, `backgroundColor`, `headerBackground`, `cardBackground`
- `useApplyThemeVariables`: lines 108-114 (legacy variable setters)
- `editor-variables.css`: legacy fallback defaults

### 2. Error/NotFound state styling for scholarly transclusion

**What**: `.standardTransclusion.notFound` / `.error` re-introduces card-style `box-shadow`, which
looks out of place on the Craft scholarly design (which uses `boxShadow: 'none'`).

**Approach**: Add `border-left-color` override to error color for scholarly mode.
The implementor should decide whether to use a theme flag or CSS-only approach.

**Ref**: Plan Section 7.2, IMPLEMENTATION_REVIEWER notes.

---

## MEDIUM PRIORITY

### 3. Heading border customization

**What**: `h1`/`h2` have hardcoded `border-bottom` in `editorContent.css`.

**Why**: Inconsistent with the new theme-controlled approach for all other borders.
Future themes may want different heading underline styles.

**Ref**: Plan Section 9.

### 4. Inline code padding & border-radius theming

**What**: Inline `code` has hardcoded `border-radius: 4px` and `padding: 0.15em 0.4em`.

**Approach**: Add to `EditorCodeTheme` (which already has `borderColor`).

**Ref**: Plan Section 9.

### 5. Write E2E test for `craft-transclusion-nested` fixture

**What**: `craft-transclusion-nested` fixture is defined in `test-fixtures.ts` but has no
corresponding E2E spec file. It was intended for verifying nesting level accent colors.

**Approach**: Add `craft-transclusion-nested-design.spec.ts` verifying:
- Level-2 transclusion uses secondary accent color
- Level-3 transclusion uses tertiary accent color
- `border-left-color` changes per nesting level

### 6. Remove dead `--thorg-editor-transclusion-card-bg` variable

**What**: This CSS variable is no longer consumed by any file after `standardTransclusion.css`
migrated to `--thorg-transclusion-background`. Can be cleaned up from:
- `editor-variables.css` (fallback default)
- `useApplyThemeVariables` (setter)

**Priority**: Low risk, harmless but dead code.

---

## LOW PRIORITY / FUTURE

### 7. Table-cell transclusion padding

**What**: Transclusions inside table cells use hardcoded `padding: 8px 10px`.
Could be theme-controlled if future designs need different nested padding.

**Ref**: Plan Section 7.3 (PARETO: use same variable with CSS override).

### 8. Per-corner border-radius

**What**: Single `border-radius` value per element. No per-corner control.

**When**: Only if a future design requires different corner radii. YAGNI for now.

### 9. CSS variable naming convention alignment

**What**: Two namespaces coexist:
- New: `--thorg-transclusion-*`, `--thorg-table-*`
- Legacy: `--thorg-editor-transclusion-*`, `--thorg-editor-table-*`

**When**: After item #1 (legacy migration) completes, the legacy namespace can be fully removed.

---

## Summary

| Priority | Count | Key items |
|----------|-------|-----------|
| HIGH     | 2     | Legacy variable migration, error state styling |
| MEDIUM   | 4     | Heading borders, code theming, nested E2E test, dead variable |
| LOW      | 3     | Table-cell padding, per-corner radius, naming cleanup |
