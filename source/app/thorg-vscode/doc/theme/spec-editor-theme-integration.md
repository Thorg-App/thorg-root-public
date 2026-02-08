# Spec: Editor Theme Integration

**Date**: 2026-02-05
**Status**: Draft
**Branch**: `research-style-related-question`

---

## Goal

Establish a clean theming boundary where the WYSIWYG editor consumes `ThemeProperties` (VSCode-agnostic) and the VSCode layer is responsible for mapping `--vscode-*` variables to it.

---

## Key Decisions

| Decision | Rationale |
|----------|-----------|
| Editor is **VSCode-agnostic** | Enables Storybook testing, unit testing without VSCode, potential reuse |
| Theme boundary is `ThemeProperties` | Single source of truth; editor consumes `ThemeProperties`, not `--vscode-*` directly |
| Editor CSS variables (`--thorg-editor-*`) populated FROM `ThemeProperties` | Not from VSCode variables directly |
| Mock themes used for dev/test | Storybook and tests use `mockLightTheme`/`mockDarkTheme` from `thorg-ui-test-tools` |

**Future work (out of scope):**
- Theme resolution fallback layers (VSCode vars → theme-specific defaults → derived colors → fallbacks)
- User override settings
- Color derivation for missing values

---

## Context Files (Read Before Starting)

| File | Purpose |
|------|---------|
| `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts` | Current `ThemeProperties` interface to extend |
| `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts` | Mock themes to update with `editor` property |
| `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editor-variables.css` | Editor CSS variables that need theme values |
| `libs/ui/thorg-wysiwyg-editor-ts/CLAUDE.md` | Documents VSCode-agnostic principle |
| `thorg-presentation/src/components/QuickQueryView/QuickQueryView/QuickQueryView.stories.tsx` | Example of how stories consume mock themes |
| `.storybook/preview.ts` | Storybook global config (currently no theme decorator) |

---

## Tasks

### Task 1: Create EditorTheme Sub-Interface

**Location**: `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts`

Add `EditorTheme` to `ThemeProperties` with editor-specific styling properties.

**CSS Variable to EditorTheme Mapping**:

| CSS Variable | EditorTheme Property |
|--------------|---------------------|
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
| `--thorg-editor-transclusion-accent` | `editor.transclusion.accent.primary` |
| `--thorg-editor-transclusion-accent-secondary` | `editor.transclusion.accent.secondary` |
| `--thorg-editor-transclusion-accent-tertiary` | `editor.transclusion.accent.tertiary` |
| `--thorg-editor-transclusion-card-bg` | `editor.transclusion.cardBackground` |
| `--thorg-table-control-color` | `editor.table.controlColor` |
| `--thorg-table-control-hover-color` | `editor.table.controlHoverColor` |
| `--thorg-table-outer-border-color` | `editor.table.outerBorderColor` |
| `--thorg-table-border-color` | `editor.table.borderColor` |
| `--thorg-table-cell-border-color` | `editor.table.cellBorderColor` |
| `--thorg-table-header-bg` | `editor.table.headerBackground` |
| `--thorg-table-header-color` | `editor.table.headerColor` |
| `--thorg-table-cell-color` | `editor.table.cellColor` |
| `--thorg-table-row-hover-bg` | `editor.table.rowHoverBackground` |

**Proposed Interface Structure**:

```typescript
// =============================================================================
// Editor Theme - WYSIWYG editor-specific styling
// =============================================================================

/** Editor text colors. */
export interface EditorTextTheme {
  /** Primary text color. */
  color: string;
  /** Secondary text color (e.g., metadata). */
  secondary: string;
  /** Muted text color (e.g., placeholders). */
  muted: string;
}

/** Editor heading colors. */
export interface EditorHeadingTheme {
  /** Bright/primary heading color (h1, h2). */
  bright: string;
  /** Secondary heading color (h3+). */
  secondary: string;
}

/** Editor link colors. */
export interface EditorLinkTheme {
  /** Default link color. */
  color: string;
  /** Link color on hover. */
  hoverColor: string;
}

/** Editor state indicator colors. */
export interface EditorStateTheme {
  /** Loading indicator color. */
  loadingColor: string;
  /** Error text color. */
  errorColor: string;
  /** Error background color. */
  errorBackground: string;
}

/** Transclusion accent colors for nesting depth. */
export interface EditorTransclusionAccentTheme {
  /** Level 1 accent (primary). */
  primary: string;
  /** Level 2 accent. */
  secondary: string;
  /** Level 3+ accent. */
  tertiary: string;
}

/** Editor transclusion block styling. */
export interface EditorTransclusionTheme {
  /** Border color for transclusion cards. */
  borderColor: string;
  /** Background color for transclusion cards. */
  backgroundColor: string;
  /** Header background color. */
  headerBackground: string;
  /** Card background (opaque base). */
  cardBackground: string;
  /** Accent colors for nesting depth. */
  accent: EditorTransclusionAccentTheme;
}

/** Editor table styling. */
export interface EditorTableTheme {
  /** Table control button color. */
  controlColor: string;
  /** Table control hover color. */
  controlHoverColor: string;
  /** Outer border color. */
  outerBorderColor: string;
  /** Internal border color. */
  borderColor: string;
  /** Cell border color. */
  cellBorderColor: string;
  /** Header background color. */
  headerBackground: string;
  /** Header text color. */
  headerColor: string;
  /** Cell text color. */
  cellColor: string;
  /** Row hover background color. */
  rowHoverBackground: string;
}

/** Complete editor theme properties. */
export interface EditorTheme {
  /** Editor background color. */
  background: string;
  /** Surface color for elevated elements. */
  surfaceDark: string;
  /** Text colors. */
  text: EditorTextTheme;
  /** Heading colors. */
  heading: EditorHeadingTheme;
  /** Link colors. */
  link: EditorLinkTheme;
  /** State indicator colors. */
  state: EditorStateTheme;
  /** Transclusion block styling. */
  transclusion: EditorTransclusionTheme;
  /** Table styling. */
  table: EditorTableTheme;
}
```

**Update `ThemeProperties`**:

```typescript
export interface ThemeProperties {
  // ... existing properties (core, typography, input, spacing, error, transitions, borders, minimap, edge) ...

  /** Editor-specific theme properties for WYSIWYG editor. */
  editor: EditorTheme;
}
```

---

### Task 2: Update Mock Themes

**Location**: `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts`

Update `mockLightTheme` and `mockDarkTheme` to include the new `editor` property.

**Approach**:
- For `mockDarkTheme`: Use values from current `editor-variables.css` (Nord-derived)
- For `mockLightTheme`: Create light-mode equivalents with appropriate contrast

**Example dark theme values** (from current CSS):
```typescript
editor: {
  background: '#2e3440',
  surfaceDark: '#3b4252',
  text: {
    color: '#d8dee9',
    secondary: '#8fbcbb',
    muted: '#9aa5b4',
  },
  heading: {
    bright: '#eceff4',
    secondary: '#e5e9f0',
  },
  link: {
    color: '#88c0d0',
    hoverColor: '#8fbcbb',
  },
  state: {
    loadingColor: '#4c566a',
    errorColor: '#bf616a',
    errorBackground: 'rgba(191, 97, 106, 0.1)',
  },
  transclusion: {
    borderColor: '#4c566a',
    backgroundColor: 'rgba(46, 52, 64, 0.5)',
    headerBackground: '#3b4252',
    cardBackground: '#2a2f3a',
    accent: {
      primary: '#5eb3d1',
      secondary: '#9b7ed9',
      tertiary: '#e0976b',
    },
  },
  table: {
    controlColor: '#88c0d0',
    controlHoverColor: '#8fbcbb',
    outerBorderColor: '#404040',
    borderColor: '#3a3a3a',
    cellBorderColor: '#2d2d2d',
    headerBackground: '#2a2a2a',
    headerColor: '#ccc',
    cellColor: '#888',
    rowHoverBackground: '#252525',
  },
}
```

---

### Task 3: Integrate Dev Bootstrap with Mock Themes

**Goal**: Dev bootstrap (Storybook, test harnesses) should use the mock themes from `thorg-ui-test-tools` instead of defining their own colors.

**Current State**:
- Stories already import `mockLightTheme`/`mockDarkTheme` from `thorg_thorg-ui-test-tools` (see `QuickQueryView.stories.tsx`)
- Storybook preview (`/.storybook/preview.ts`) has no global theme decorator

**Changes Needed**:
1. Verify all stories use mock themes consistently (no hardcoded colors)
2. Consider adding a Storybook decorator that provides theme context if components need it
3. Once `EditorTheme` is added, editor component stories should pass `theme.editor` to editor components

---

## Acceptance Criteria

- [ ] `EditorTheme` interface exists in `ThemeProperties.ts` with all sub-interfaces
- [ ] `ThemeProperties` includes `editor: EditorTheme`
- [ ] All existing exports from `thorg-core-data-only-ts` continue to work
- [ ] `mockLightTheme` includes valid `editor` values
- [ ] `mockDarkTheme` includes valid `editor` values (matching current CSS vars)
- [ ] Existing stories continue to work (TypeScript compilation passes)
- [ ] `npm run compile:core` succeeds
- [ ] `./compile.sh` succeeds

---

## Related Documentation

- `doc/theme/research-on-feasability-of-using-themes.md` - Feasibility research
- `libs/ui/thorg-wysiwyg-editor-ts/CLAUDE.md` - VSCode-agnostic principle
