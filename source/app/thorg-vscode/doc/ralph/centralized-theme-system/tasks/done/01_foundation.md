# Phase 01: Foundation — Hook & PreSetThemes.Craft

## Objective
Create the centralized `useApplyThemeVariables` hook and `PreSetThemes.Craft` constant in `thorg-react-primitives`, establishing the foundation that Phase 02 will migrate all components to.

## Prerequisites
- None (this is the first phase)

## Scope

### In Scope
- Add `@thorg/core-data-only` as dependency of `thorg-react-primitives`
- Create `useApplyThemeVariables(theme: ThemeProperties): void` hook
- Establish CSS variable naming convention and mapping for ALL `ThemeProperties` fields
- Create `PreSetThemes` class with `static readonly Craft: ThemeProperties`
- Unit tests for the hook (verifies CSS variables are set on `:root`)
- Unit tests for `PreSetThemes.Craft` (validates completeness and expected values)

### Out of Scope
- Removing old theme code (Phase 02)
- Migrating existing components (Phase 02)
- Other design themes (Terminal, Nord, etc.)

## Implementation Guidance

### Directory Structure
```
thorg-react-primitives/src/
├── theme/
│   ├── index.ts                          # Barrel: exports hook + PreSetThemes
│   ├── useApplyThemeVariables.ts         # The centralized hook
│   ├── useApplyThemeVariables.test.ts    # Hook tests
│   ├── PreSetThemes.ts                   # Static class with preset themes
│   ├── PreSetThemes.test.ts              # Theme validation tests
│   └── cssVariableMap.ts                 # ThemeProperties field → CSS var name mapping
├── index.ts                              # Updated barrel (add theme exports)
```

### CSS Variable Naming Convention

Extend existing `--thorg-editor-*` / `--thorg-table-*` patterns to all categories:

| ThemeProperties Group | CSS Variable Prefix | Example |
|-----------------------|---------------------|---------|
| `core` | `--thorg-core-` | `--thorg-core-bg`, `--thorg-core-text-color` |
| `core.backgrounds` | `--thorg-core-bg-` | `--thorg-core-bg-page`, `--thorg-core-bg-surface` |
| `core.borders` | `--thorg-core-border-` | `--thorg-core-border-muted`, `--thorg-core-border-default` |
| `typography` | `--thorg-typo-` | `--thorg-typo-font-family`, `--thorg-typo-font-size-small` |
| `typography.fontFamilies` | `--thorg-typo-ff-` | `--thorg-typo-ff-prose`, `--thorg-typo-ff-heading`, `--thorg-typo-ff-mono` |
| `typography.headingFontSize` | `--thorg-typo-heading-` | `--thorg-typo-heading-h1`, `--thorg-typo-heading-h2` |
| `typography.lineHeights` | `--thorg-typo-lh-` | `--thorg-typo-lh-tight`, `--thorg-typo-lh-normal` |
| `state` | `--thorg-state-` | `--thorg-state-error-color`, `--thorg-state-warning-bg` |
| `input` | `--thorg-input-` | `--thorg-input-bg`, `--thorg-input-text-color` |
| `spacing` | `--thorg-spacing-` | `--thorg-spacing-small`, `--thorg-spacing-medium` |
| `error` | `--thorg-error-` | `--thorg-error-color`, `--thorg-error-border-color` |
| `transitions` | `--thorg-transition-` | `--thorg-transition-duration-short` |
| `borders` | `--thorg-border-` | `--thorg-border-width-default`, `--thorg-border-radius-default` |
| `minimap` | `--thorg-minimap-` | `--thorg-minimap-bg`, `--thorg-minimap-slider-bg` |
| `edge` | `--thorg-edge-` | `--thorg-edge-stroke-default`, `--thorg-edge-pattern-primary` |
| `editor.*` | `--thorg-editor-*` | **Keep existing names** (47 vars already established) |
| `editor.table.*` | `--thorg-table-*` | **Keep existing names** |
| `designExtensions.accent` | `--thorg-ext-accent-` | `--thorg-ext-accent-primary`, `--thorg-ext-accent-hover` |
| `designExtensions.reference` | `--thorg-ext-ref-` | `--thorg-ext-ref-color`, `--thorg-ext-ref-hover` |
| `designExtensions.letterSpacing` | `--thorg-ext-ls-` | `--thorg-ext-ls-tight`, `--thorg-ext-ls-wide` |

**Critical**: The 47 existing `--thorg-editor-*` and `--thorg-table-*` variable names MUST be preserved exactly — existing CSS files in `thorg-wysiwyg-editor-ts` already reference them.

### Hook Implementation Pattern

```typescript
// useApplyThemeVariables.ts
export function useApplyThemeVariables(theme: ThemeProperties): void {
  useEffect(() => {
    const root = document.documentElement;

    // ========= REQUIRED — always set =========
    // Core
    root.style.setProperty('--thorg-core-bg', theme.core.backgroundColor);
    root.style.setProperty('--thorg-core-text-color', theme.core.textColor);
    // ... all required fields ...

    // Editor (preserve existing 47 variable names)
    root.style.setProperty('--thorg-editor-text-color', theme.editor.text.color);
    // ... all 47 editor vars (same names as useEditorThemeVariables) ...

    // ========= OPTIONAL — only if present =========
    if (theme.designExtensions?.accent) {
      root.style.setProperty('--thorg-ext-accent-primary', theme.designExtensions.accent.primary);
      // ...
    }
    if (theme.designExtensions?.reference) {
      root.style.setProperty('--thorg-ext-ref-color', theme.designExtensions.reference.color);
      // ...
    }
    if (theme.designExtensions?.letterSpacing) {
      root.style.setProperty('--thorg-ext-ls-tight', theme.designExtensions.letterSpacing.tight);
      // ...
    }
  }, [theme]);
}
```

Consider extracting the variable name mapping into `cssVariableMap.ts` so it can be tested independently and potentially reused. This is a judgment call for the implementor — a flat mapping object or a structured traversal are both acceptable.

### PreSetThemes.Craft Values

Source: `1_craft-design-showcase.html` in `.ai_out/ux-design-cohesive-themes/design-approaches/`.

Key Craft design characteristics:
- **Backgrounds**: Dark palette (`#1a1b1e` page, `#222428` surface, `#1e1f23` code)
- **Text**: Light on dark (`#d8dce3` body, `#f0f2f5` headings, `#9ca3af` secondary)
- **Prose font**: `"Charter", "Georgia", "Cambria", "Times New Roman", serif`
- **Heading font**: `"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif`
- **Mono font**: `"JetBrains Mono", "Fira Code", "Source Code Pro", "Consolas", monospace`
- **Accent (scholarly blue)**: `#6b8cce` primary, `#8ba3db` hover
- **Reference (warm gold)**: `#b8a07a` primary, `#d4bc96` hover
- **Border tiers**: `#2d2f35` muted, `#3d4048` default, `#4a4d55` emphasis
- **Line heights**: `1.3` tight, `1.75` normal, `1.9` relaxed
- **Heading scale**: Augmented Fourth (1.414) — h1: `2rem`, h2: `1.602rem`, h3: `1.414rem`

For fields not explicitly in the Craft showcase (minimap, edge, input, etc.), derive sensible values from the Craft color palette (e.g., input background = surface color, minimap bg = page color).

### Dependency Setup

Add to `thorg-react-primitives/package.json`:
```json
"dependencies": {
  "@thorg/core-data-only": "workspace:*",
  "react": "^19.2.0",
  "react-dom": "^19.2.0"
}
```

And to `tsconfig.app.json` paths if needed.

## Acceptance Criteria
- [ ] `@thorg/core-data-only` added as dependency of `thorg-react-primitives`
- [ ] `useApplyThemeVariables` hook exists and sets CSS vars for ALL required `ThemeProperties` fields on `:root`
- [ ] Optional `designExtensions` CSS vars are only set when the extension is present
- [ ] Existing 47 `--thorg-editor-*` / `--thorg-table-*` variable names are preserved exactly
- [ ] `PreSetThemes.Craft` is a complete, valid `ThemeProperties` object with Craft design values
- [ ] Hook and PreSetThemes are exported from `thorg-react-primitives` barrel
- [ ] Unit tests verify CSS variables are correctly set for all categories
- [ ] Unit tests verify optional extensions are conditionally applied
- [ ] `./compile.sh` succeeds
- [ ] `npm run test` passes (existing tests unaffected)

## Notes
- The CSS variable naming map is a key artifact — it defines the contract between JS and CSS for the entire app. Get it right in this phase.
- `PreSetThemes` is a static class (not a module of loose constants) per project conventions favoring classes over free-floating functions.
- The `editor-variables.css` file in `thorg-wysiwyg-editor-ts` currently provides CSS defaults for editor vars. It will be addressed in Phase 02 — for now, the hook's values will override those defaults at runtime.
