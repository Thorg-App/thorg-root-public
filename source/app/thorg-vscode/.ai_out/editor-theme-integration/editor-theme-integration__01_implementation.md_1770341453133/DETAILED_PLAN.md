# Detailed Implementation Plan: Editor Theme Integration (Phase 01)

## Problem Understanding

**Goal**: Extend the existing `ThemeProperties` interface with an `EditorTheme` sub-interface that covers all 45 CSS variables defined in `editor-variables.css`. This creates a clean theming boundary: the WYSIWYG editor consumes `ThemeProperties` (VSCode-agnostic), while the VSCode layer maps `--vscode-*` variables to it.

**Key Constraints**:
- `thorg-core-data-only-ts` is a DATA-ONLY library (interfaces, types only -- no logic, no side effects)
- `thorg-wysiwyg-editor-ts` MUST remain VSCode-agnostic (no `--vscode-*` CSS variables)
- No stories exist yet inside `thorg-wysiwyg-editor-ts`
- The hook follows the `ThorgResizable` pattern: `useEffect` + `document.documentElement.style.setProperty()`
- All 45 CSS variables from `editor-variables.css` must be mapped

**Assumptions**:
- The CSS variable values in `editor-variables.css` remain the default fallbacks (`:root` definitions stay)
- The hook overrides these at runtime when theme data is provided
- No editor stories exist yet, so "Storybook wiring" means preparing the hook export and documenting usage -- NOT creating new stories from scratch (that would be scope creep)

---

## High-Level Architecture

```
ThemeProperties (data-only interface in @thorg/core-data-only)
    |-- core, typography, input, ... (existing)
    |-- editor: EditorTheme (NEW)
            |-- text: EditorTextTheme
            |-- heading: EditorHeadingTheme
            |-- link: EditorLinkTheme
            |-- state: EditorStateTheme
            |-- transclusion: EditorTransclusionTheme
            |-- table: EditorTableTheme
            |-- typography: EditorTypographyTheme
            |-- spacing: EditorSpacingTheme
            |-- borders: EditorBordersTheme
            |-- transitions: EditorTransitionsTheme
            |-- background: string
            |-- surfaceDark: string

createVSCodeTheme() [thorg-presentation]
    |-- Returns ThemeProperties with editor mapped to --vscode-* vars
    |   (hardcoded defaults with // #todo for unmapped)

mockLightTheme / mockDarkTheme [thorg-ui-test-tools]
    |-- Concrete color values for editor property

useEditorThemeVariables(editor: EditorTheme) [thorg-wysiwyg-editor-ts]
    |-- useEffect + setProperty() to inject all 45 CSS variables
```

---

## Implementation Steps

### Step 1: Create EditorTheme Sub-Interfaces in ThemeProperties.ts

**File**: `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts`

**What to do**: Add 10 new sub-interfaces and the root `EditorTheme` interface, then add `editor: EditorTheme` to `ThemeProperties`. Follow the existing file pattern (section dividers with `// ====`, TSDoc on every interface and property).

**Interface Definitions** (all 45 CSS variables mapped):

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
  /** Table control size. */
  controlSize: string;
  /** Table control button size. */
  controlBtnSize: string;
  /** Table control border radius. */
  controlBorderRadius: string;
  /** Table right margin. */
  marginRight: string;
  /** Table border radius. */
  borderRadius: string;
  /** Outer border width. */
  outerBorderWidth: string;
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
  /** Header font weight. */
  headerWeight: string;
  /** Cell text color. */
  cellColor: string;
  /** Cell vertical padding. */
  cellPaddingVertical: string;
  /** Cell horizontal padding. */
  cellPaddingHorizontal: string;
  /** Row hover background color. */
  rowHoverBackground: string;
  /** Table font size. */
  fontSize: string;
}

/** Editor-specific typography. */
export interface EditorTypographyTheme {
  /** Editor font family. */
  fontFamily: string;
  /** Small font size. */
  fontSizeSmall: string;
}

/** Editor-specific spacing. */
export interface EditorSpacingTheme {
  /** Extra small spacing. */
  xs: string;
  /** Small spacing. */
  sm: string;
  /** Medium spacing. */
  md: string;
  /** Content area padding. */
  contentPadding: string;
}

/** Editor-specific border properties. */
export interface EditorBordersTheme {
  /** Default border radius. */
  radius: string;
  /** Default border width. */
  width: string;
}

/** Editor-specific transition properties. */
export interface EditorTransitionsTheme {
  /** Default transition duration. */
  duration: string;
}

/** Complete editor theme properties for WYSIWYG editor. */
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
  /** Editor-specific typography. */
  typography: EditorTypographyTheme;
  /** Editor-specific spacing. */
  spacing: EditorSpacingTheme;
  /** Editor-specific borders. */
  borders: EditorBordersTheme;
  /** Editor-specific transitions. */
  transitions: EditorTransitionsTheme;
}
```

**Then update `ThemeProperties`**:

Add `editor: EditorTheme` to the interface and update the JSDoc's "organized into" list:

```typescript
export interface ThemeProperties {
  // ... existing properties ...
  /** Editor theme - WYSIWYG editor styling. */
  editor: EditorTheme;
}
```

**Exports**: No changes needed. The existing barrel file at `src/theme/index.ts` already does `export * from './ThemeProperties'`, so all new interfaces will be automatically exported.

**Verification**: `npm run compile:core` should succeed.

---

### Step 2: Update Mock Themes

**File**: `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts`

**What to do**: Add `editor` property to both `mockLightTheme` and `mockDarkTheme`.

**`mockDarkTheme.editor`**: Use the exact values from the current `editor-variables.css`. These are all literally in the CSS file. Full mapping:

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
    controlSize: '20px',
    controlBtnSize: '24px',
    controlBorderRadius: '6px',
    marginRight: '20px',
    borderRadius: '8px',
    outerBorderWidth: '2px',
    outerBorderColor: '#404040',
    borderColor: '#3a3a3a',
    cellBorderColor: '#2d2d2d',
    headerBackground: '#2a2a2a',
    headerColor: '#ccc',
    headerWeight: '600',
    cellColor: '#888',
    cellPaddingVertical: '0.875rem',
    cellPaddingHorizontal: '1.25rem',
    rowHoverBackground: '#252525',
    fontSize: '0.95rem',
  },
  typography: {
    fontFamily: 'inherit',
    fontSizeSmall: '0.85em',
  },
  spacing: {
    xs: '4px',
    sm: '8px',
    md: '12px',
    contentPadding: '1rem',
  },
  borders: {
    radius: '3px',
    width: '1px',
  },
  transitions: {
    duration: '150ms',
  },
},
```

**`mockLightTheme.editor`**: Create light-mode values with appropriate contrast. The implementor should follow these guidelines:
- Light backgrounds (white/near-white)
- Dark text colors for readability
- Muted colors should be lighter than in dark theme
- Table/transclusion styling should use light-appropriate borders/backgrounds
- Keep spacing, typography, border sizes, and transitions identical to dark theme (these are theme-independent layout values)

Suggested light theme values:

```typescript
editor: {
  background: '#ffffff',
  surfaceDark: '#f0f0f0',
  text: {
    color: '#2e3440',
    secondary: '#4c566a',
    muted: '#7b8794',
  },
  heading: {
    bright: '#2e3440',
    secondary: '#3b4252',
  },
  link: {
    color: '#0366d6',
    hoverColor: '#0550ae',
  },
  state: {
    loadingColor: '#d8dee9',
    errorColor: '#d73a49',
    errorBackground: 'rgba(215, 58, 73, 0.1)',
  },
  transclusion: {
    borderColor: '#d0d7de',
    backgroundColor: 'rgba(246, 248, 250, 0.5)',
    headerBackground: '#f0f0f0',
    cardBackground: '#f6f8fa',
    accent: {
      primary: '#0969da',
      secondary: '#8250df',
      tertiary: '#bf8700',
    },
  },
  table: {
    controlColor: '#0366d6',
    controlHoverColor: '#0550ae',
    controlSize: '20px',
    controlBtnSize: '24px',
    controlBorderRadius: '6px',
    marginRight: '20px',
    borderRadius: '8px',
    outerBorderWidth: '2px',
    outerBorderColor: '#d0d7de',
    borderColor: '#e1e4e8',
    cellBorderColor: '#eaecef',
    headerBackground: '#f6f8fa',
    headerColor: '#24292e',
    headerWeight: '600',
    cellColor: '#586069',
    cellPaddingVertical: '0.875rem',
    cellPaddingHorizontal: '1.25rem',
    rowHoverBackground: '#f6f8fa',
    fontSize: '0.95rem',
  },
  typography: {
    fontFamily: 'inherit',
    fontSizeSmall: '0.85em',
  },
  spacing: {
    xs: '4px',
    sm: '8px',
    md: '12px',
    contentPadding: '1rem',
  },
  borders: {
    radius: '3px',
    width: '1px',
  },
  transitions: {
    duration: '150ms',
  },
},
```

**Verification**: TypeScript compilation should pass. The `ThemeProperties` type enforces completeness.

---

### Step 3: Update VSCode Mapping

**File**: `thorg-presentation/src/styling/vscodeTheme.ts`

**What to do**: Add the `editor` property to the object returned by `createVSCodeTheme()`.

**Mapping Strategy**:
- Map VSCode CSS variables where clear equivalents exist
- Use hardcoded defaults (matching `editor-variables.css` values) for editor-specific properties with NO VSCode equivalent
- Mark ALL hardcoded values with `// #todo: derive from VSCode theme`
- Layout values (spacing, sizes, weights) are theme-independent and need no `// #todo`

**VSCode Variable Mappings** (where known equivalents exist):

| EditorTheme Property | VSCode Variable |
|---------------------|-----------------|
| `background` | `var(--vscode-editor-background)` |
| `text.color` | `var(--vscode-editor-foreground)` |
| `link.color` | `var(--vscode-textLink-foreground)` |
| `link.hoverColor` | `var(--vscode-textLink-activeForeground)` |
| `state.errorColor` | `var(--vscode-errorForeground)` |
| `state.errorBackground` | Hardcoded (`// #todo`) |
| `text.secondary` | Hardcoded (`// #todo`) |
| `text.muted` | Hardcoded (`// #todo`) |
| `surfaceDark` | Hardcoded (`// #todo`) |
| `heading.bright` | Hardcoded (`// #todo`) |
| `heading.secondary` | Hardcoded (`// #todo`) |
| `state.loadingColor` | Hardcoded (`// #todo`) |
| All transclusion properties | Hardcoded (`// #todo`) |
| All table color properties | Hardcoded (`// #todo`) |

**Implementation**:

```typescript
editor: {
  background: 'var(--vscode-editor-background)',
  surfaceDark: '#3b4252', // #todo: derive from VSCode theme
  text: {
    color: 'var(--vscode-editor-foreground)',
    secondary: '#8fbcbb', // #todo: derive from VSCode theme
    muted: '#9aa5b4', // #todo: derive from VSCode theme
  },
  heading: {
    bright: '#eceff4', // #todo: derive from VSCode theme
    secondary: '#e5e9f0', // #todo: derive from VSCode theme
  },
  link: {
    color: 'var(--vscode-textLink-foreground)',
    hoverColor: 'var(--vscode-textLink-activeForeground)',
  },
  state: {
    loadingColor: '#4c566a', // #todo: derive from VSCode theme
    errorColor: 'var(--vscode-errorForeground)',
    errorBackground: 'rgba(191, 97, 106, 0.1)', // #todo: derive from VSCode theme
  },
  transclusion: {
    borderColor: '#4c566a', // #todo: derive from VSCode theme
    backgroundColor: 'rgba(46, 52, 64, 0.5)', // #todo: derive from VSCode theme
    headerBackground: '#3b4252', // #todo: derive from VSCode theme
    cardBackground: '#2a2f3a', // #todo: derive from VSCode theme
    accent: {
      primary: '#5eb3d1', // #todo: derive from VSCode theme
      secondary: '#9b7ed9', // #todo: derive from VSCode theme
      tertiary: '#e0976b', // #todo: derive from VSCode theme
    },
  },
  table: {
    controlColor: '#88c0d0', // #todo: derive from VSCode theme
    controlHoverColor: '#8fbcbb', // #todo: derive from VSCode theme
    controlSize: '20px',
    controlBtnSize: '24px',
    controlBorderRadius: '6px',
    marginRight: '20px',
    borderRadius: '8px',
    outerBorderWidth: '2px',
    outerBorderColor: '#404040', // #todo: derive from VSCode theme
    borderColor: '#3a3a3a', // #todo: derive from VSCode theme
    cellBorderColor: '#2d2d2d', // #todo: derive from VSCode theme
    headerBackground: '#2a2a2a', // #todo: derive from VSCode theme
    headerColor: '#ccc', // #todo: derive from VSCode theme
    headerWeight: '600',
    cellColor: '#888', // #todo: derive from VSCode theme
    cellPaddingVertical: '0.875rem',
    cellPaddingHorizontal: '1.25rem',
    rowHoverBackground: '#252525', // #todo: derive from VSCode theme
    fontSize: '0.95rem',
  },
  typography: {
    fontFamily: 'var(--vscode-font-family)',
    fontSizeSmall: '0.85em',
  },
  spacing: {
    xs: '4px',
    sm: '8px',
    md: '12px',
    contentPadding: '1rem',
  },
  borders: {
    radius: '3px',
    width: '1px',
  },
  transitions: {
    duration: '150ms',
  },
},
```

**Verification**: `npm run compile:core` and `./compile.sh` should succeed.

---

### Step 4: Create CSS Variable Injection Hook

**File**: `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts` (NEW file)

**What to do**: Create a React hook that takes `EditorTheme` and sets all 45 CSS variables on `document.documentElement` via `useEffect`.

**Important Design Notes**:
- The `src/hooks/` directory does not exist yet -- create it
- Import `EditorTheme` from `@thorg/core-data-only` (the package name of `thorg-core-data-only-ts`)
- Follow the pattern from `ThorgResizable.tsx` lines 36-44
- Use `useEffect` with `[editor]` dependency
- Set ALL 45 CSS variables that correspond to the CSS vars in `editor-variables.css`

**Implementation Pattern**:

```typescript
import { useEffect } from 'react';
import type { EditorTheme } from '@thorg/core-data-only';

/**
 * Injects EditorTheme values as CSS custom properties on the document root.
 *
 * This bridges the ThemeProperties data model with the CSS variable system
 * used by editor components. The CSS variables defined in editor-variables.css
 * provide defaults; this hook overrides them with theme-specific values at runtime.
 *
 * @param editor - The editor theme properties to apply
 */
export function useEditorThemeVariables(editor: EditorTheme): void {
  useEffect(() => {
    const root = document.documentElement;

    // Base colors
    root.style.setProperty('--thorg-editor-text-color', editor.text.color);
    root.style.setProperty('--thorg-editor-text-secondary', editor.text.secondary);
    root.style.setProperty('--thorg-editor-text-muted', editor.text.muted);
    root.style.setProperty('--thorg-editor-background', editor.background);
    root.style.setProperty('--thorg-editor-surface-dark', editor.surfaceDark);

    // Headings
    root.style.setProperty('--thorg-editor-heading-bright', editor.heading.bright);
    root.style.setProperty('--thorg-editor-heading-secondary', editor.heading.secondary);

    // Links
    root.style.setProperty('--thorg-editor-link-color', editor.link.color);
    root.style.setProperty('--thorg-editor-link-hover-color', editor.link.hoverColor);

    // State
    root.style.setProperty('--thorg-editor-loading-color', editor.state.loadingColor);
    root.style.setProperty('--thorg-editor-error-color', editor.state.errorColor);
    root.style.setProperty('--thorg-editor-error-background', editor.state.errorBackground);

    // Transclusion
    root.style.setProperty('--thorg-editor-transclusion-border', editor.transclusion.borderColor);
    root.style.setProperty('--thorg-editor-transclusion-background', editor.transclusion.backgroundColor);
    root.style.setProperty('--thorg-editor-transclusion-header-background', editor.transclusion.headerBackground);
    root.style.setProperty('--thorg-editor-transclusion-card-bg', editor.transclusion.cardBackground);
    root.style.setProperty('--thorg-editor-transclusion-accent', editor.transclusion.accent.primary);
    root.style.setProperty('--thorg-editor-transclusion-accent-secondary', editor.transclusion.accent.secondary);
    root.style.setProperty('--thorg-editor-transclusion-accent-tertiary', editor.transclusion.accent.tertiary);

    // Table
    root.style.setProperty('--thorg-table-control-color', editor.table.controlColor);
    root.style.setProperty('--thorg-table-control-hover-color', editor.table.controlHoverColor);
    root.style.setProperty('--thorg-table-control-size', editor.table.controlSize);
    root.style.setProperty('--thorg-table-control-btn-size', editor.table.controlBtnSize);
    root.style.setProperty('--thorg-table-control-border-radius', editor.table.controlBorderRadius);
    root.style.setProperty('--thorg-table-margin-right', editor.table.marginRight);
    root.style.setProperty('--thorg-table-border-radius', editor.table.borderRadius);
    root.style.setProperty('--thorg-table-outer-border-width', editor.table.outerBorderWidth);
    root.style.setProperty('--thorg-table-outer-border-color', editor.table.outerBorderColor);
    root.style.setProperty('--thorg-table-border-color', editor.table.borderColor);
    root.style.setProperty('--thorg-table-cell-border-color', editor.table.cellBorderColor);
    root.style.setProperty('--thorg-table-header-bg', editor.table.headerBackground);
    root.style.setProperty('--thorg-table-header-color', editor.table.headerColor);
    root.style.setProperty('--thorg-table-header-weight', editor.table.headerWeight);
    root.style.setProperty('--thorg-table-cell-color', editor.table.cellColor);
    root.style.setProperty('--thorg-table-cell-padding-vertical', editor.table.cellPaddingVertical);
    root.style.setProperty('--thorg-table-cell-padding-horizontal', editor.table.cellPaddingHorizontal);
    root.style.setProperty('--thorg-table-row-hover-bg', editor.table.rowHoverBackground);
    root.style.setProperty('--thorg-table-font-size', editor.table.fontSize);

    // Typography
    root.style.setProperty('--thorg-editor-font-family', editor.typography.fontFamily);
    root.style.setProperty('--thorg-editor-font-size-small', editor.typography.fontSizeSmall);

    // Spacing
    root.style.setProperty('--thorg-editor-spacing-xs', editor.spacing.xs);
    root.style.setProperty('--thorg-editor-spacing-sm', editor.spacing.sm);
    root.style.setProperty('--thorg-editor-spacing-md', editor.spacing.md);
    root.style.setProperty('--thorg-editor-content-padding', editor.spacing.contentPadding);

    // Borders
    root.style.setProperty('--thorg-editor-border-radius', editor.borders.radius);
    root.style.setProperty('--thorg-editor-border-width', editor.borders.width);

    // Transitions
    root.style.setProperty('--thorg-editor-transition-duration', editor.transitions.duration);
  }, [editor]);
}
```

**DRY Consideration**: The CSS variable names appear in TWO places: `editor-variables.css` (definitions) and this hook (runtime overrides). This is intentional, not duplication -- they represent different concerns (static defaults vs. runtime injection). A mapping constant could be extracted, but it would add complexity for marginal benefit at this stage. Flag for potential future DRY-up if the list grows.

---

### Step 5: Export the Hook from the Library's Public API

**File**: `libs/ui/thorg-wysiwyg-editor-ts/src/external/index.ts`

**What to do**: Add an export for the new hook.

```typescript
// Theme hook
export { useEditorThemeVariables } from '../hooks/useEditorThemeVariables';
```

Also re-export `EditorTheme` type for consumers:

```typescript
export type { EditorTheme } from '@thorg/core-data-only';
```

---

### Step 6: Storybook Wiring (Documentation + Readiness)

**Current State**: There are NO stories inside `thorg-wysiwyg-editor-ts`. All existing stories are in `thorg-presentation/`.

**What to do**: Since no editor stories exist, "Storybook wiring" means:

1. **Verify the hook is importable from the library** -- confirm the export chain works
2. **No new stories to create** -- the acceptance criteria says "Editor stories use mock themes via the hook" but there are no editor stories yet. Creating full editor stories is a separate concern and out of scope for this infrastructure task.
3. **If the implementor wants to verify visually**: They can modify the `DevBootstrapApp` (the dev entry point at `src/App.tsx` / `src/internal/dev/DevBootstrapApp.tsx`) to call `useEditorThemeVariables(mockDarkTheme.editor)` as a smoke test.

**IMPORTANT**: The `thorg-wysiwyg-editor-ts` library depends on `@thorg/core-data-only` but does NOT currently depend on `thorg_thorg-ui-test-tools`. The mock themes library is a devDependency. The implementor must verify that the `package.json` for `thorg-wysiwyg-editor-ts` includes `thorg_thorg-ui-test-tools` as a devDependency if they want to use it in dev/test.

---

## Implementation Order

The steps MUST be executed in this order due to type dependencies:

1. **Step 1**: `ThemeProperties.ts` -- Create interfaces (everything else depends on this)
2. **Step 2**: `mockThemes.ts` -- Implement concrete values (depends on Step 1 for types)
3. **Step 3**: `vscodeTheme.ts` -- Add VSCode mapping (depends on Step 1 for types)
4. **Step 4**: `useEditorThemeVariables.ts` -- Create hook (depends on Step 1 for types)
5. **Step 5**: `index.ts` (editor external) -- Export the hook (depends on Step 4)
6. **Step 6**: Verification and Storybook readiness (depends on all above)

**Commit Strategy**: Commit after Step 1+2 (interface + mocks compile), then after Step 3 (VSCode mapping compiles), then after Step 4+5 (hook + export).

---

## Testing Strategy

### Compile-Time Verification (Primary)
- `npm run compile:core` after Steps 1-3
- `./compile.sh` after all steps
- TypeScript enforces completeness: `ThemeProperties` requires `editor`, so mock themes and VSCode theme MUST include it

### Unit Test for Hook (Step 4)

**File**: `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts` (NEW)

The hook test should verify that CSS variables are set on `document.documentElement`.

```typescript
// Test approach:
// GIVEN a mock EditorTheme object
// WHEN useEditorThemeVariables is called with it
// THEN all 45 CSS variables are set on document.documentElement

// Use @testing-library/react's renderHook
// Verify document.documentElement.style.getPropertyValue('--thorg-editor-text-color') matches
```

**Key test cases**:
1. All 45 CSS variables are set when hook is called
2. CSS variables update when editor theme changes (new reference)

**Test pattern**: Use `renderHook` from `@testing-library/react`, check `document.documentElement.style.getPropertyValue(...)` for a representative subset (no need to assert all 45 individually -- checking a sample from each sub-interface covers the pattern).

### Existing Tests
- Run `npm run test` to confirm no existing tests break
- The mock themes are used in existing stories (`QuickQueryView.stories.tsx` etc.) -- if they compile, the TypeScript contract is satisfied

---

## File Change Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts` | MODIFY | Add 10 sub-interfaces + `EditorTheme` + update `ThemeProperties` |
| `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts` | MODIFY | Add `editor` property to both mock themes |
| `thorg-presentation/src/styling/vscodeTheme.ts` | MODIFY | Add `editor` property to `createVSCodeTheme()` return |
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts` | NEW | CSS variable injection hook |
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts` | NEW | Hook unit test |
| `libs/ui/thorg-wysiwyg-editor-ts/src/external/index.ts` | MODIFY | Export hook and `EditorTheme` type |

---

## Codebase Divergences and Flags

### Flag 1: Spec vs Implementation Task -- CSS Variable Count Discrepancy

The original spec (`spec-editor-theme-integration.md`) lists 27 CSS variables in its mapping table. The implementation task (`01_implementation.md`) lists all 45 CSS variables (including table sizing, spacing, typography, borders, transitions). The high-level plan references "ALL 45 editor CSS variables."

**Resolution**: Follow the implementation task and high-level plan -- map ALL 45 CSS variables from `editor-variables.css`. The spec was an earlier draft that only covered color variables.

### Flag 2: No Existing Editor Stories

The acceptance criteria includes "Editor stories use mock themes via the hook" but there are zero stories in `thorg-wysiwyg-editor-ts`. Creating Storybook stories for the editor is a significant separate effort.

**Resolution**: This step should be interpreted as "the hook is exported and ready for stories to consume." Creating actual editor stories is future work.

### Flag 3: Package Dependency for Dev Bootstrap

If the implementor wants to use `mockDarkTheme` in the editor's `DevBootstrapApp`, the `thorg-wysiwyg-editor-ts` package.json must have `thorg_thorg-ui-test-tools` as a devDependency. Verify this before attempting import.

---

## Acceptance Criteria Checklist

- [ ] `EditorTheme` interface exists with all sub-interfaces in `ThemeProperties.ts`
- [ ] All 45 CSS variables from `editor-variables.css` are mapped to interface properties
- [ ] `ThemeProperties.editor` property exists with type `EditorTheme`
- [ ] All existing exports from `thorg-core-data-only-ts` continue to work
- [ ] `mockLightTheme.editor` has valid values with appropriate light-mode contrast
- [ ] `mockDarkTheme.editor` has valid values matching current `editor-variables.css`
- [ ] `createVSCodeTheme()` returns `editor` property with VSCode mappings
- [ ] Hardcoded values in VSCode mapping are marked with `// #todo: derive from VSCode theme`
- [ ] `useEditorThemeVariables()` hook exists in `thorg-wysiwyg-editor-ts/src/hooks/`
- [ ] Hook is exported from `thorg-wysiwyg-editor-ts`'s public API (`src/external/index.ts`)
- [ ] Hook has unit test verifying CSS variable injection
- [ ] `npm run compile:core` succeeds
- [ ] `./compile.sh` succeeds
- [ ] Existing tests pass (`npm run test`)
