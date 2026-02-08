# Phase 01: Foundation -- Implementation Plan

## Problem Understanding

**Goal**: Create the centralized `useApplyThemeVariables` React hook and `PreSetThemes.Craft` constant in `thorg-react-primitives`, establishing the CSS variable contract that Phase 02 will migrate all components to.

**Key Constraints**:
- The 47 existing `--thorg-editor-*` and `--thorg-table-*` CSS variable names MUST be preserved exactly (existing CSS references them).
- `thorg-react-primitives` is Purple layer (React-dependent, NodeJS-free). Adding `@thorg/core-data-only` (Green) as dependency is architecturally valid.
- `PreSetThemes` is a static class per project convention (not loose constants).
- Required `ThemeProperties` fields always produce CSS vars; optional `designExtensions` only when present.
- Phase 01 is additive -- no existing code is removed or migrated.

**Assumptions**:
- The `ThemeProperties` interface is stable and will not change during this phase.
- The mock themes in `thorg-ui-test-tools` are currently missing some recently-added required fields (e.g., `core.backgrounds`, `core.borders`, `typography.fontFamilies`, `typography.headingFontSize`, `typography.lineHeights`, `state`, `editor.wikiLink`, `editor.blockquote`, `editor.code`, `editor.mark`). This is a pre-existing issue and updating them is out of scope for Phase 01 (but is flagged as a concern -- see Open Questions).

---

## High-Level Architecture

```
@thorg/core-data-only (Green layer)
  |-- ThemeProperties interface
  |-- EditorThemeDefaults constants
  |
  v
thorg-react-primitives (Purple layer) -- NEW in Phase 01
  |-- src/theme/
  |     |-- cssVariableMap.ts          (ThemeProperties field -> CSS var name mapping)
  |     |-- useApplyThemeVariables.ts  (hook: ThemeProperties -> :root CSS custom properties)
  |     |-- PreSetThemes.ts           (static class with Craft constant)
  |     |-- index.ts                  (barrel for theme/)
  |
  |-- src/index.ts                    (updated barrel -- re-exports theme)
```

The data flow:
1. `PreSetThemes.Craft` is a concrete `ThemeProperties` object.
2. A React app calls `useApplyThemeVariables(PreSetThemes.Craft)`.
3. The hook sets CSS custom properties on `document.documentElement`.
4. Any CSS in any component can consume `var(--thorg-*)`.

---

## Implementation Phases

### Step 1: Dependency Setup

**Goal**: Add `@thorg/core-data-only` as a dependency of `thorg-react-primitives`.

**Components Affected**: `thorg-react-primitives/package.json`

**Key Steps**:
1. Add `"@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts"` to the `dependencies` section of `libs/ui/thorg-react-primitives/package.json`.
   - Follow the same pattern used by `thorg-wysiwyg-editor-ts` (see its `package.json` line 24).
2. Run `npm install` from the `thorg-vscode` root to wire up the dependency.
3. Verify that `import type { ThemeProperties } from '@thorg/core-data-only'` resolves in a `.ts` file under `thorg-react-primitives/src/`.

**Dependencies**: None.

**Verification**: TypeScript import of `ThemeProperties` compiles without error.

---

### Step 2: CSS Variable Name Mapping (`cssVariableMap.ts`)

**Goal**: Define the single-source-of-truth mapping from every `ThemeProperties` field path to its CSS variable name. This is the contract between JS and CSS.

**Components Affected**: New file `libs/ui/thorg-react-primitives/src/theme/cssVariableMap.ts`

**Key Steps**:
1. Create a flat array/object structure that maps `ThemeProperties` field paths to CSS variable names.
2. Use a typed structure so that if `ThemeProperties` adds a required field, the mapping will fail to compile unless updated.

**Design Decision -- Mapping Structure**:

Use two separate mappings: one for required fields (always applied) and one for optional design extensions (conditionally applied). Each entry is a tuple of `[cssVarName, accessor-function]`.

The implementor has two reasonable approaches:
- **Approach A (Recommended)**: A flat constant object mapping CSS var names to dot-path strings, with a utility function that reads values by path. Simpler, more maintainable.
- **Approach B**: Separate constants per category. More verbose but grouping is clearer.

Either way, the key artifact is the CSS variable name list. Here is the **complete CSS variable mapping**:

#### Core Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-core-bg` | `core.backgroundColor` |
| `--thorg-core-text-color` | `core.textColor` |
| `--thorg-core-text-opacity-secondary` | `core.textOpacity.secondary` |
| `--thorg-core-text-opacity-tertiary` | `core.textOpacity.tertiary` |
| `--thorg-core-highlight-bg` | `core.highlightBackgroundColor` |
| `--thorg-core-highlight-text` | `core.highlightTextColor` |
| `--thorg-core-border-color` | `core.borderColor` |
| `--thorg-core-bg-page` | `core.backgrounds.page` |
| `--thorg-core-bg-surface` | `core.backgrounds.surface` |
| `--thorg-core-bg-elevated` | `core.backgrounds.elevated` |
| `--thorg-core-bg-code` | `core.backgrounds.code` |
| `--thorg-core-border-muted` | `core.borders.muted` |
| `--thorg-core-border-default` | `core.borders.default` |
| `--thorg-core-border-emphasis` | `core.borders.emphasis` |

#### Typography Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-typo-font-family` | `typography.fontFamily` |
| `--thorg-typo-ff-prose` | `typography.fontFamilies.prose` |
| `--thorg-typo-ff-heading` | `typography.fontFamilies.heading` |
| `--thorg-typo-ff-mono` | `typography.fontFamilies.mono` |
| `--thorg-typo-font-size-small` | `typography.fontSize.small` |
| `--thorg-typo-font-size-medium` | `typography.fontSize.medium` |
| `--thorg-typo-font-size-large` | `typography.fontSize.large` |
| `--thorg-typo-heading-h1` | `typography.headingFontSize.h1` |
| `--thorg-typo-heading-h2` | `typography.headingFontSize.h2` |
| `--thorg-typo-heading-h3` | `typography.headingFontSize.h3` |
| `--thorg-typo-heading-h4` | `typography.headingFontSize.h4` |
| `--thorg-typo-heading-h5` | `typography.headingFontSize.h5` |
| `--thorg-typo-heading-h6` | `typography.headingFontSize.h6` |
| `--thorg-typo-font-weight-medium` | `typography.fontWeight.medium` |
| `--thorg-typo-font-weight-bold` | `typography.fontWeight.bold` |
| `--thorg-typo-line-height-base` | `typography.lineHeightBase` |
| `--thorg-typo-lh-tight` | `typography.lineHeights.tight` |
| `--thorg-typo-lh-normal` | `typography.lineHeights.normal` |
| `--thorg-typo-lh-relaxed` | `typography.lineHeights.relaxed` |

#### State Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-state-error-color` | `state.errorColor` |
| `--thorg-state-error-bg` | `state.errorBackground` |
| `--thorg-state-warning-color` | `state.warningColor` |
| `--thorg-state-warning-bg` | `state.warningBackground` |
| `--thorg-state-loading-color` | `state.loadingColor` |

#### State Theme Variables -- Optional

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-state-success-color` | `state.successColor` |
| `--thorg-state-success-bg` | `state.successBackground` |

Note: `state.successColor` and `state.successBackground` are optional on the interface (`?` suffix). Treat them the same way as `designExtensions` -- only set if present.

#### Input Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-input-bg` | `input.backgroundColor` |
| `--thorg-input-text-color` | `input.textColor` |
| `--thorg-input-placeholder-color` | `input.placeholderColor` |
| `--thorg-input-border-color` | `input.borderColor` |
| `--thorg-input-list-hover-bg` | `input.listItemHoverBackgroundColor` |
| `--thorg-input-results-max-height` | `input.resultsListMaxHeight` |

#### Spacing Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-spacing-small` | `spacing.small` |
| `--thorg-spacing-medium` | `spacing.medium` |
| `--thorg-spacing-large` | `spacing.large` |
| `--thorg-spacing-x-large` | `spacing.xLarge` |

#### Error Theme Variables (legacy)

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-error-color` | `error.color` |
| `--thorg-error-border-color` | `error.borderColor` |

#### Transitions Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-transition-duration-short` | `transitions.durationShort` |
| `--thorg-transition-timing-default` | `transitions.timingFunctionDefault` |

#### Borders Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-border-width-default` | `borders.widthDefault` |
| `--thorg-border-radius-default` | `borders.radiusDefault` |

#### Minimap Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-minimap-bg` | `minimap.background` |
| `--thorg-minimap-slider-bg` | `minimap.slider.background` |
| `--thorg-minimap-slider-hover-bg` | `minimap.slider.hoverBackground` |
| `--thorg-minimap-fg-opacity` | `minimap.foregroundOpacity` |

#### Edge Theme Variables

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-edge-stroke-default` | `edge.stroke.default` |
| `--thorg-edge-stroke-emphasis` | `edge.stroke.emphasis` |
| `--thorg-edge-stroke-faded` | `edge.stroke.faded` |
| `--thorg-edge-pattern-primary` | `edge.pattern.primary` |
| `--thorg-edge-pattern-secondary` | `edge.pattern.secondary` |
| `--thorg-edge-decoration-shadow` | `edge.decorationShadow` |

#### Editor Theme Variables (PRESERVE EXISTING 47 NAMES)

These are the exact CSS variable names currently used by `useEditorThemeVariables` in `thorg-wysiwyg-editor-ts`. They MUST remain identical.

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-editor-text-color` | `editor.text.color` |
| `--thorg-editor-text-secondary` | `editor.text.secondary` |
| `--thorg-editor-text-muted` | `editor.text.muted` |
| `--thorg-editor-background` | `editor.background` |
| `--thorg-editor-surface-dark` | `editor.surfaceDark` |
| `--thorg-editor-heading-bright` | `editor.heading.bright` |
| `--thorg-editor-heading-secondary` | `editor.heading.secondary` |
| `--thorg-editor-link-color` | `editor.link.color` |
| `--thorg-editor-link-hover-color` | `editor.link.hoverColor` |
| `--thorg-editor-loading-color` | `editor.state.loadingColor` |
| `--thorg-editor-error-color` | `editor.state.errorColor` |
| `--thorg-editor-error-background` | `editor.state.errorBackground` |
| `--thorg-editor-transclusion-border` | `editor.transclusion.borderColor` |
| `--thorg-editor-transclusion-background` | `editor.transclusion.backgroundColor` |
| `--thorg-editor-transclusion-header-background` | `editor.transclusion.headerBackground` |
| `--thorg-editor-transclusion-card-bg` | `editor.transclusion.cardBackground` |
| `--thorg-editor-transclusion-accent` | `editor.transclusion.accent.primary` |
| `--thorg-editor-transclusion-accent-secondary` | `editor.transclusion.accent.secondary` |
| `--thorg-editor-transclusion-accent-tertiary` | `editor.transclusion.accent.tertiary` |
| `--thorg-table-control-color` | `editor.table.controlColor` |
| `--thorg-table-control-hover-color` | `editor.table.controlHoverColor` |
| `--thorg-table-control-size` | `editor.table.controlSize` |
| `--thorg-table-control-btn-size` | `editor.table.controlBtnSize` |
| `--thorg-table-control-border-radius` | `editor.table.controlBorderRadius` |
| `--thorg-table-margin-right` | `editor.table.marginRight` |
| `--thorg-table-border-radius` | `editor.table.borderRadius` |
| `--thorg-table-outer-border-width` | `editor.table.outerBorderWidth` |
| `--thorg-table-outer-border-color` | `editor.table.outerBorderColor` |
| `--thorg-table-border-color` | `editor.table.borderColor` |
| `--thorg-table-cell-border-color` | `editor.table.cellBorderColor` |
| `--thorg-table-header-bg` | `editor.table.headerBackground` |
| `--thorg-table-header-color` | `editor.table.headerColor` |
| `--thorg-table-header-weight` | `editor.table.headerWeight` |
| `--thorg-table-cell-color` | `editor.table.cellColor` |
| `--thorg-table-cell-padding-vertical` | `editor.table.cellPaddingVertical` |
| `--thorg-table-cell-padding-horizontal` | `editor.table.cellPaddingHorizontal` |
| `--thorg-table-row-hover-bg` | `editor.table.rowHoverBackground` |
| `--thorg-table-font-size` | `editor.table.fontSize` |
| `--thorg-editor-font-family` | `editor.typography.fontFamily` |
| `--thorg-editor-font-size-small` | `editor.typography.fontSizeSmall` |
| `--thorg-editor-spacing-xs` | `editor.spacing.xs` |
| `--thorg-editor-spacing-sm` | `editor.spacing.sm` |
| `--thorg-editor-spacing-md` | `editor.spacing.md` |
| `--thorg-editor-content-padding` | `editor.spacing.contentPadding` |
| `--thorg-editor-border-radius` | `editor.borders.radius` |
| `--thorg-editor-border-width` | `editor.borders.width` |
| `--thorg-editor-transition-duration` | `editor.transitions.duration` |

**NEW editor variables** (fields added to ThemeProperties but not yet in `useEditorThemeVariables`):

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-editor-warning-color` | `editor.state.warningColor` |
| `--thorg-editor-warning-background` | `editor.state.warningBackground` |
| `--thorg-editor-wikilink-color` | `editor.wikiLink.color` |
| `--thorg-editor-wikilink-hover-color` | `editor.wikiLink.hoverColor` |
| `--thorg-editor-wikilink-bg` | `editor.wikiLink.backgroundColor` |
| `--thorg-editor-wikilink-hover-bg` | `editor.wikiLink.hoverBackgroundColor` |
| `--thorg-editor-wikilink-broken-color` | `editor.wikiLink.brokenColor` |
| `--thorg-editor-blockquote-border-color` | `editor.blockquote.borderColor` |
| `--thorg-editor-blockquote-bg` | `editor.blockquote.backgroundColor` |
| `--thorg-editor-blockquote-text-color` | `editor.blockquote.textColor` |
| `--thorg-editor-code-bg` | `editor.code.background` |
| `--thorg-editor-code-text-color` | `editor.code.textColor` |
| `--thorg-editor-code-border-color` | `editor.code.borderColor` |
| `--thorg-editor-mark-bg` | `editor.mark.backgroundColor` |
| `--thorg-editor-mark-text-color` | `editor.mark.textColor` |

#### Design Extensions -- Optional (only set when present)

| CSS Variable Name | ThemeProperties Path |
|---|---|
| `--thorg-ext-accent-primary` | `designExtensions.accent.primary` |
| `--thorg-ext-accent-hover` | `designExtensions.accent.hover` |
| `--thorg-ext-accent-muted` | `designExtensions.accent.muted` |
| `--thorg-ext-accent-faint` | `designExtensions.accent.faint` |
| `--thorg-ext-ref-color` | `designExtensions.reference.color` |
| `--thorg-ext-ref-hover` | `designExtensions.reference.hoverColor` |
| `--thorg-ext-ref-muted-bg` | `designExtensions.reference.mutedBackground` |
| `--thorg-ext-ls-tight` | `designExtensions.letterSpacing.tight` |
| `--thorg-ext-ls-normal` | `designExtensions.letterSpacing.normal` |
| `--thorg-ext-ls-wide` | `designExtensions.letterSpacing.wide` |

**Total variable count**:
- Required: ~109 (14 core + 19 typo + 5 state + 6 input + 4 spacing + 2 error + 2 transitions + 2 borders + 4 minimap + 6 edge + 47 editor-existing + 15 editor-new = ~126 -- see exact list above)
- Optional (state.success*): 2
- Optional (designExtensions): 10
- Grand total: ~138

**Verification**: The mapping file should export the CSS var names as constants for test assertions.

---

### Step 3: Hook Implementation (`useApplyThemeVariables.ts`)

**Goal**: Create a React hook that takes `ThemeProperties` and sets all corresponding CSS custom properties on `:root`.

**Components Affected**: New file `libs/ui/thorg-react-primitives/src/theme/useApplyThemeVariables.ts`

**Key Steps**:
1. Import `ThemeProperties` (type-only) from `@thorg/core-data-only`.
2. Import the mapping from `cssVariableMap.ts`.
3. In a `useEffect`, iterate over required mappings and call `root.style.setProperty()` for each.
4. For optional `state.successColor`/`state.successBackground`: check presence, set only if defined.
5. For optional `designExtensions`: check `theme.designExtensions?.accent`, `.reference`, `.letterSpacing` -- set only if the sub-object is present.
6. Dependency array: `[theme]` -- the hook re-applies when the theme object reference changes.

**Implementation Pattern** (see task spec for pseudocode):

```typescript
export function useApplyThemeVariables(theme: ThemeProperties): void {
  useEffect(() => {
    const root = document.documentElement;

    // ======== REQUIRED -- always set ========
    // Use the mapping from cssVariableMap.ts
    applyRequiredVariables(root, theme);

    // ======== OPTIONAL -- only if present ========
    applyOptionalStateVariables(root, theme.state);
    applyOptionalDesignExtensions(root, theme.designExtensions);
  }, [theme]);
}
```

Consider extracting `applyRequiredVariables`, `applyOptionalStateVariables`, `applyOptionalDesignExtensions` as pure (non-React) helper functions. This improves testability -- the helpers can be tested without `renderHook`.

**Dependencies**: Step 2 (cssVariableMap).

**Verification**: Unit tests pass (Step 5).

---

### Step 4: PreSetThemes.Craft (`PreSetThemes.ts`)

**Goal**: Create a static class holding the Craft theme as a complete, valid `ThemeProperties` object.

**Components Affected**: New file `libs/ui/thorg-react-primitives/src/theme/PreSetThemes.ts`

**Key Steps**:
1. Create a `PreSetThemes` class with a `static readonly Craft: ThemeProperties` member.
2. Populate all values from the `craftTheme` object defined in `1_craft-design-showcase.html`.
3. Use `satisfies ThemeProperties` for compile-time validation.

**Craft Theme Values** (from showcase HTML, lines 24-291):

```typescript
export class PreSetThemes {
  static readonly Craft: ThemeProperties = {
    core: {
      backgroundColor: '#1a1b1e',
      textColor: '#d8dce3',
      textOpacity: { secondary: '0.7', tertiary: '0.5' },
      highlightBackgroundColor: 'rgba(107, 140, 206, 0.08)',
      highlightTextColor: '#f0f2f5',
      borderColor: '#3d4048',
      backgrounds: { page: '#1a1b1e', surface: '#222428', elevated: '#222428', code: '#1e1f23' },
      borders: { muted: '#2d2f35', default: '#3d4048', emphasis: '#4a4d55' },
    },
    typography: {
      fontFamily: '"Charter", "Georgia", "Cambria", "Times New Roman", serif',
      fontFamilies: {
        prose: '"Charter", "Georgia", "Cambria", "Times New Roman", serif',
        heading: '"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
        mono: '"JetBrains Mono", "Fira Code", "Source Code Pro", "Consolas", monospace',
      },
      fontSize: { small: '0.875rem', medium: '1rem', large: '1.125rem' },
      headingFontSize: { h1: '2rem', h2: '1.602rem', h3: '1.414rem', h4: '1.266rem', h5: '1.125rem', h6: '1rem' },
      fontWeight: { medium: '500', bold: '600' },
      lineHeightBase: '1.75',
      lineHeights: { tight: '1.3', normal: '1.75', relaxed: '1.9' },
    },
    state: {
      errorColor: '#cf6679',
      errorBackground: 'rgba(207, 102, 121, 0.1)',
      warningColor: '#c9a962',
      warningBackground: 'rgba(201, 169, 98, 0.1)',
      loadingColor: '#5a5d66',
      // successColor and successBackground intentionally omitted (Craft doesn't use them)
    },
    input: {
      backgroundColor: '#222428',
      textColor: '#d8dce3',
      placeholderColor: '#6b7280',
      borderColor: '#3d4048',
      listItemHoverBackgroundColor: 'rgba(107, 140, 206, 0.08)',
      resultsListMaxHeight: '300px',
    },
    spacing: { small: '0.5rem', medium: '1rem', large: '1.5rem', xLarge: '2rem' },
    error: { color: '#cf6679', borderColor: '#cf6679' },
    transitions: { durationShort: '200ms', timingFunctionDefault: 'ease' },
    borders: { widthDefault: '1px', radiusDefault: '3px' },
    minimap: {
      background: '#15161a',
      slider: { background: 'rgba(107, 140, 206, 0.2)', hoverBackground: 'rgba(107, 140, 206, 0.3)' },
      foregroundOpacity: '0.7',
    },
    edge: {
      stroke: { default: '#6b8cce', emphasis: '#b8a07a', faded: '#3d4048' },
      pattern: { primary: '#6b8cce', secondary: '#b8a07a' },
      decorationShadow: 'rgba(0, 0, 0, 0.3)',
    },
    editor: {
      background: '#1a1b1e',
      surfaceDark: '#15161a',
      text: { color: '#d8dce3', secondary: '#9ca3af', muted: '#6b7280' },
      heading: { bright: '#f0f2f5', secondary: '#d8dce3' },
      link: { color: '#6b8cce', hoverColor: '#8ba3db' },
      wikiLink: {
        color: '#6b8cce', hoverColor: '#8ba3db',
        backgroundColor: 'transparent', hoverBackgroundColor: 'transparent',
        brokenColor: '#cf6679',
      },
      state: {
        loadingColor: '#5a5d66', errorColor: '#cf6679',
        errorBackground: 'rgba(207, 102, 121, 0.1)',
        warningColor: '#c9a962', warningBackground: 'rgba(201, 169, 98, 0.1)',
      },
      transclusion: {
        borderColor: '#3d4048', backgroundColor: 'transparent',
        headerBackground: 'transparent', cardBackground: 'transparent',
        accent: { primary: '#3d4048', secondary: '#4a4d55', tertiary: '#2d2f35' },
      },
      table: {
        controlColor: '#6b7280', controlHoverColor: '#9ca3af',
        controlSize: '24px', controlBtnSize: '20px', controlBorderRadius: '3px',
        marginRight: '0', borderRadius: '0', outerBorderWidth: '0',
        outerBorderColor: 'transparent', borderColor: '#3d4048',
        cellBorderColor: '#2d2f35', headerBackground: 'transparent',
        headerColor: '#f0f2f5', headerWeight: '600', cellColor: '#d8dce3',
        cellPaddingVertical: '0.6em', cellPaddingHorizontal: '1.5em',
        rowHoverBackground: 'rgba(107, 140, 206, 0.08)', fontSize: '0.875rem',
      },
      blockquote: { borderColor: '#3d4048', backgroundColor: 'transparent', textColor: '#9ca3af' },
      code: { background: '#1e1f23', textColor: '#d8dce3', borderColor: '#2d2f35' },
      mark: { backgroundColor: 'rgba(184, 160, 122, 0.15)', textColor: '#f0f2f5' },
      typography: {
        fontFamily: '"Charter", "Georgia", "Cambria", "Times New Roman", serif',
        fontSizeSmall: '0.875rem',
      },
      spacing: { xs: '0.25rem', sm: '0.5rem', md: '1rem', contentPadding: '1.5rem' },
      borders: { radius: '3px', width: '1px' },
      transitions: { duration: '200ms' },
    },
    designExtensions: {
      reference: { color: '#b8a07a', hoverColor: '#d4bc96', mutedBackground: 'rgba(184, 160, 122, 0.15)' },
      accent: { primary: '#6b8cce', hover: '#8ba3db', muted: '#3d4a66', faint: 'rgba(107, 140, 206, 0.08)' },
      letterSpacing: { tight: '-0.02em', normal: '0', wide: '0.05em' },
    },
  } satisfies ThemeProperties;
}
```

**Note**: The Craft table layout values differ from `EDITOR_TABLE_LAYOUT_DEFAULTS` (the Craft design uses different sizing -- `controlSize: '24px'` vs default `'20px'`, etc.). This is intentional -- Craft has its own distinct table treatment.

**Dependencies**: Step 1 (dependency setup).

**Verification**: TypeScript compilation succeeds. Unit tests verify structure and sample values.

---

### Step 5: Barrel Exports

**Goal**: Export the new theme module from `thorg-react-primitives`.

**Components Affected**:
- New file `libs/ui/thorg-react-primitives/src/theme/index.ts`
- Modified file `libs/ui/thorg-react-primitives/src/index.ts`

**Key Steps**:
1. Create `src/theme/index.ts`:
   ```typescript
   export { useApplyThemeVariables } from './useApplyThemeVariables';
   export { PreSetThemes } from './PreSetThemes';
   ```
   The `cssVariableMap` is NOT exported from the barrel (it is an internal implementation detail). Export the CSS var name constants only if needed for testing -- this can be a test-only import.

2. Update `src/index.ts` to add:
   ```typescript
   // Theme
   export { useApplyThemeVariables, PreSetThemes } from './theme';
   ```

**Dependencies**: Steps 2-4.

**Verification**: Consumer code can `import { useApplyThemeVariables, PreSetThemes } from 'thorg_thorg-react-primitives'`.

---

### Step 6: Unit Tests

**Goal**: Comprehensive tests for the hook and PreSetThemes.

**Components Affected**:
- New file `libs/ui/thorg-react-primitives/src/theme/useApplyThemeVariables.test.ts`
- New file `libs/ui/thorg-react-primitives/src/theme/PreSetThemes.test.ts`

#### 6a. useApplyThemeVariables Tests

Follow the GIVEN/WHEN/THEN pattern used by the existing `useEditorThemeVariables.test.ts`.

**Test Scenarios**:

```
describe('useApplyThemeVariables')
  describe('GIVEN a complete ThemeProperties with designExtensions')
    describe('WHEN the hook is rendered')
      THEN sets core CSS variables on document root
      THEN sets typography CSS variables
      THEN sets state CSS variables
      THEN sets input CSS variables
      THEN sets spacing CSS variables
      THEN sets error CSS variables
      THEN sets transition CSS variables
      THEN sets border CSS variables
      THEN sets minimap CSS variables
      THEN sets edge CSS variables
      THEN sets editor text/heading/link CSS variables (preserving existing names)
      THEN sets editor state CSS variables
      THEN sets editor transclusion CSS variables
      THEN sets editor table CSS variables (preserving existing names)
      THEN sets editor wikiLink CSS variables
      THEN sets editor blockquote CSS variables
      THEN sets editor code CSS variables
      THEN sets editor mark CSS variables
      THEN sets editor typography/spacing/border/transition CSS variables
      THEN sets design extension accent CSS variables
      THEN sets design extension reference CSS variables
      THEN sets design extension letterSpacing CSS variables

  describe('GIVEN a ThemeProperties WITHOUT designExtensions')
    describe('WHEN the hook is rendered')
      THEN sets all required CSS variables
      THEN does NOT set --thorg-ext-* CSS variables (no pollution)

  describe('GIVEN a ThemeProperties with partial designExtensions (only accent, no reference)')
    describe('WHEN the hook is rendered')
      THEN sets accent CSS variables
      THEN does NOT set reference CSS variables
      THEN does NOT set letterSpacing CSS variables

  describe('GIVEN a theme change')
    WHEN re-rendered with a different theme THEN updates CSS variables

  describe('GIVEN optional state.successColor is present')
    WHEN the hook is rendered THEN sets --thorg-state-success-color

  describe('GIVEN optional state.successColor is absent')
    WHEN the hook is rendered THEN does NOT set --thorg-state-success-color
```

**Test Helper**:
```typescript
function getCssVar(name: string): string {
  return document.documentElement.style.getPropertyValue(name);
}
```

**Test Data**: Create minimal `ThemeProperties` objects for testing. Do NOT depend on `thorg-ui-test-tools` mock themes (they are missing fields). Instead, create local test fixtures that are complete and use `satisfies ThemeProperties` for compile-time safety.

Alternatively, use `PreSetThemes.Craft` itself as the primary test fixture -- it is guaranteed complete.

#### 6b. PreSetThemes Tests

```
describe('PreSetThemes')
  describe('Craft')
    THEN is a valid ThemeProperties (compile-time check via satisfies)
    THEN has expected core background color (#1a1b1e)
    THEN has expected typography prose font family (Charter...)
    THEN has expected heading font family (Inter...)
    THEN has design extensions with accent, reference, and letterSpacing
    THEN accent primary is scholarly blue (#6b8cce)
    THEN reference color is warm gold (#b8a07a)
    THEN has all 6 heading font sizes
    THEN has all line height variants
```

**Dependencies**: Steps 2-5.

**Verification**: `npm run test:unit:run` passes within `thorg-react-primitives`.

---

## Technical Considerations

### Error Handling
- The hook is a pure side-effect hook -- no error states to handle.
- If `document.documentElement` is not available (SSR), the hook should be a no-op. However, since this is a VSCode webview environment, SSR is not a concern. A simple `if (!document?.documentElement) return;` guard is sufficient for safety without overengineering.

### Performance
- Setting ~140 CSS variables on `:root` is a negligible operation (sub-millisecond).
- The `[theme]` dependency array means the effect only runs when the theme reference changes, not on every render.
- No need for memoization or optimization.

### Compile-Time Safety
- `PreSetThemes.Craft` using `satisfies ThemeProperties` ensures that if a new required field is added to `ThemeProperties`, the Craft constant will fail to compile until updated.
- The CSS variable mapping should also have compile-time guarantees. Consider having a function that takes `ThemeProperties` as input (not `unknown`) so TypeScript checks field access.

---

## Testing Strategy Summary

| Test | Framework | What It Verifies |
|---|---|---|
| `useApplyThemeVariables.test.ts` | Vitest + happy-dom + @testing-library/react | CSS vars set on :root for required fields |
| `useApplyThemeVariables.test.ts` | Same | Optional design extension vars only set when present |
| `useApplyThemeVariables.test.ts` | Same | Theme re-application on change |
| `useApplyThemeVariables.test.ts` | Same | Optional state.success* vars only set when present |
| `PreSetThemes.test.ts` | Vitest | Craft theme has expected values |
| `PreSetThemes.test.ts` | Vitest | Craft theme satisfies ThemeProperties (compile-time) |
| Compile check | `./compile.sh` | Everything compiles (existing tests unaffected) |

---

## Acceptance Criteria (Automated)

1. `@thorg/core-data-only` is listed as dependency in `thorg-react-primitives/package.json`.
2. `import { useApplyThemeVariables, PreSetThemes } from 'thorg_thorg-react-primitives'` resolves.
3. Rendering `useApplyThemeVariables(PreSetThemes.Craft)` sets `--thorg-core-bg` to `#1a1b1e` on `:root`.
4. All 47 existing `--thorg-editor-*` / `--thorg-table-*` variable names are set when hook is called with Craft theme.
5. `--thorg-ext-accent-primary` is set to `#6b8cce` when Craft theme is applied (has designExtensions).
6. `--thorg-ext-accent-primary` is NOT set when a theme without designExtensions is applied.
7. `PreSetThemes.Craft.core.backgroundColor` equals `'#1a1b1e'`.
8. `PreSetThemes.Craft.designExtensions?.accent?.primary` equals `'#6b8cce'`.
9. `./compile.sh` succeeds.
10. `npm run test` passes (existing tests unaffected).

---

## Open Questions / Decisions Needed

### #QUESTION_FOR_HUMAN: Mock Theme Completeness

The existing `mockDarkTheme` and `mockLightTheme` in `thorg-ui-test-tools` are **missing several required fields** from the current `ThemeProperties` interface:
- `core.backgrounds` (BackgroundTiersTheme)
- `core.borders` (BorderTiersTheme)
- `typography.fontFamilies` (FontFamilyTheme)
- `typography.headingFontSize` (HeadingFontSizeTheme)
- `typography.lineHeights` (LineHeightTheme)
- `state` (StateColorsTheme -- entire section)
- `editor.wikiLink` (EditorWikiLinkTheme)
- `editor.state.warningColor`, `editor.state.warningBackground`
- `editor.blockquote` (EditorBlockquoteTheme)
- `editor.code` (EditorCodeTheme)
- `editor.mark` (EditorMarkTheme)

This means `mockDarkTheme` and `mockLightTheme` likely do NOT typecheck against the current `ThemeProperties` interface (unless TypeScript compilation of that file is somehow bypassed or the fields were added but not yet required).

**Question**: Should updating the mock themes be included in Phase 01, or should it be deferred? The Phase 01 tests for `useApplyThemeVariables` need complete `ThemeProperties` test fixtures -- using `PreSetThemes.Craft` itself (or creating local test-only fixtures) avoids this issue for now.

**Recommendation**: Defer mock theme updates. Use `PreSetThemes.Craft` as the primary test fixture for Phase 01 tests, and create a minimal local fixture for the "no designExtensions" test case.

### Design Decision: cssVariableMap Structure

The implementor should decide between:
- **Flat approach**: A single mapping object/array. Simpler to understand and search.
- **Structured approach**: Separate functions per category. More modular.

**Recommendation**: Flat approach with the mapping embedded directly in the `useApplyThemeVariables` implementation (via explicit `setProperty` calls, matching the pattern in `useEditorThemeVariables`). The mapping table in this plan document serves as the spec. Extracting a separate `cssVariableMap.ts` is only warranted if the mapping will be reused elsewhere (e.g., for CSS-in-JS theme objects or cleanup logic). For Phase 01, inlining is simpler.

If the implementor wants testability of the mapping itself without rendering a hook, they can extract the pure helper functions (`applyRequiredVariables`, etc.) and test those directly.

---

## File Summary

| File | Action | Description |
|---|---|---|
| `libs/ui/thorg-react-primitives/package.json` | MODIFY | Add `@thorg/core-data-only` dependency |
| `libs/ui/thorg-react-primitives/src/theme/index.ts` | CREATE | Barrel for theme module |
| `libs/ui/thorg-react-primitives/src/theme/useApplyThemeVariables.ts` | CREATE | Centralized hook |
| `libs/ui/thorg-react-primitives/src/theme/useApplyThemeVariables.test.ts` | CREATE | Hook tests |
| `libs/ui/thorg-react-primitives/src/theme/PreSetThemes.ts` | CREATE | Static class with Craft |
| `libs/ui/thorg-react-primitives/src/theme/PreSetThemes.test.ts` | CREATE | PreSetThemes validation |
| `libs/ui/thorg-react-primitives/src/index.ts` | MODIFY | Add theme exports |
