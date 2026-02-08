# Phase 01: Implementation

## Objective
Create the complete EditorTheme infrastructure: interface definition, mock themes, VSCode mapping, CSS variable injection hook, and Storybook wiring.

## Prerequisites
- None - this is the first and only phase

## Scope

### In Scope
1. **EditorTheme Interface** - Create in `ThemeProperties.ts`
2. **Mock Themes** - Add `editor` property to `mockLightTheme` and `mockDarkTheme`
3. **VSCode Mapping** - Add `editor` to `createVSCodeTheme()`
4. **CSS Variable Hook** - Create `useEditorThemeVariables()` in `thorg-wysiwyg-editor-ts`
5. **Storybook Wiring** - Wire editor stories to use mock themes via the hook

### Out of Scope
- Theme resolution fallback layers
- Color derivation for missing values
- Theme variant system (Relaxed/Focused)
- User override settings

## Implementation Guidance

### 1. EditorTheme Interface

**File:** `libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts`

Follow existing patterns in the file (section dividers, TSDoc comments, nested interfaces).

**CSS Variable to Interface Mapping** (from `editor-variables.css`):

```
# Colors
--thorg-editor-text-color         → editor.text.color
--thorg-editor-text-secondary     → editor.text.secondary
--thorg-editor-text-muted         → editor.text.muted
--thorg-editor-background         → editor.background
--thorg-editor-surface-dark       → editor.surfaceDark
--thorg-editor-heading-bright     → editor.heading.bright
--thorg-editor-heading-secondary  → editor.heading.secondary
--thorg-editor-link-color         → editor.link.color
--thorg-editor-link-hover-color   → editor.link.hoverColor
--thorg-editor-loading-color      → editor.state.loadingColor
--thorg-editor-error-color        → editor.state.errorColor
--thorg-editor-error-background   → editor.state.errorBackground

# Transclusion
--thorg-editor-transclusion-border              → editor.transclusion.borderColor
--thorg-editor-transclusion-background          → editor.transclusion.backgroundColor
--thorg-editor-transclusion-header-background   → editor.transclusion.headerBackground
--thorg-editor-transclusion-card-bg             → editor.transclusion.cardBackground
--thorg-editor-transclusion-accent              → editor.transclusion.accent.primary
--thorg-editor-transclusion-accent-secondary    → editor.transclusion.accent.secondary
--thorg-editor-transclusion-accent-tertiary     → editor.transclusion.accent.tertiary

# Table
--thorg-table-control-color           → editor.table.controlColor
--thorg-table-control-hover-color     → editor.table.controlHoverColor
--thorg-table-control-size            → editor.table.controlSize
--thorg-table-control-btn-size        → editor.table.controlBtnSize
--thorg-table-control-border-radius   → editor.table.controlBorderRadius
--thorg-table-margin-right            → editor.table.marginRight
--thorg-table-border-radius           → editor.table.borderRadius
--thorg-table-outer-border-width      → editor.table.outerBorderWidth
--thorg-table-outer-border-color      → editor.table.outerBorderColor
--thorg-table-border-color            → editor.table.borderColor
--thorg-table-cell-border-color       → editor.table.cellBorderColor
--thorg-table-header-bg               → editor.table.headerBackground
--thorg-table-header-color            → editor.table.headerColor
--thorg-table-header-weight           → editor.table.headerWeight
--thorg-table-cell-color              → editor.table.cellColor
--thorg-table-cell-padding-vertical   → editor.table.cellPaddingVertical
--thorg-table-cell-padding-horizontal → editor.table.cellPaddingHorizontal
--thorg-table-row-hover-bg            → editor.table.rowHoverBackground
--thorg-table-font-size               → editor.table.fontSize

# Typography
--thorg-editor-font-family      → editor.typography.fontFamily
--thorg-editor-font-size-small  → editor.typography.fontSizeSmall

# Spacing
--thorg-editor-spacing-xs       → editor.spacing.xs
--thorg-editor-spacing-sm       → editor.spacing.sm
--thorg-editor-spacing-md       → editor.spacing.md
--thorg-editor-content-padding  → editor.spacing.contentPadding

# Borders
--thorg-editor-border-radius  → editor.borders.radius
--thorg-editor-border-width   → editor.borders.width

# Transitions
--thorg-editor-transition-duration → editor.transitions.duration
```

### 2. Mock Themes

**File:** `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts`

- `mockDarkTheme.editor`: Use current values from `editor-variables.css` (Nord-derived)
- `mockLightTheme.editor`: Create light-mode equivalents with appropriate contrast

### 3. VSCode Mapping

**File:** `thorg-presentation/src/styling/vscodeTheme.ts`

Map VSCode variables where equivalents exist:
```typescript
editor: {
  background: 'var(--vscode-editor-background)',
  text: {
    color: 'var(--vscode-editor-foreground)',
    // ...
  },
  link: {
    color: 'var(--vscode-textLink-foreground)',
    hoverColor: 'var(--vscode-textLink-activeForeground)',
  },
  // Properties without VSCode equivalents use hardcoded defaults:
  transclusion: {
    accent: {
      primary: '#5eb3d1', // #todo: derive from VSCode theme
      // ...
    },
  },
  // ...
}
```

**IMPORTANT:** Mark ALL hardcoded values with `// #todo` comment for future derivation work.

### 4. CSS Variable Injection Hook

**File:** `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts` (new file)

Follow the pattern from `ThorgResizable.tsx`:
```typescript
import { useEffect } from 'react';
import type { EditorTheme } from 'thorg-core-data-only-ts';

export function useEditorThemeVariables(editor: EditorTheme): void {
  useEffect(() => {
    const root = document.documentElement;

    // Text colors
    root.style.setProperty('--thorg-editor-text-color', editor.text.color);
    root.style.setProperty('--thorg-editor-text-secondary', editor.text.secondary);
    // ... all 45 variables

  }, [editor]);
}
```

Export from the library's public API (index.ts or appropriate barrel file).

### 5. Storybook Wiring

Find editor component stories and wire them to use mock themes:
```typescript
import { mockDarkTheme } from 'thorg-ui-test-tools';
import { useEditorThemeVariables } from '../hooks/useEditorThemeVariables';

// In story decorator or component wrapper:
useEditorThemeVariables(mockDarkTheme.editor);
```

## Acceptance Criteria

- [ ] `EditorTheme` interface exists with all sub-interfaces
- [ ] All 45 CSS variables are mapped to interface properties
- [ ] `ThemeProperties.editor` property exists
- [ ] All existing exports from `thorg-core-data-only-ts` continue to work
- [ ] `mockLightTheme.editor` has valid values
- [ ] `mockDarkTheme.editor` has valid values matching current CSS
- [ ] `createVSCodeTheme()` returns `editor` property
- [ ] Hardcoded values in VSCode mapping are marked with `// #todo`
- [ ] `useEditorThemeVariables()` hook exists and is exported
- [ ] Editor stories use mock themes via the hook
- [ ] `npm run compile:core` succeeds
- [ ] `./compile.sh` succeeds
- [ ] Existing tests pass

## Notes

- Reference `doc/theme/spec-editor-theme-integration.md` for detailed interface structure proposal
- Reference `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editor-variables.css` for current CSS variable values
- Follow existing patterns in `ThemeProperties.ts` for interface organization (section dividers, TSDoc)
- The hook follows the established pattern from `ThorgResizable.tsx`
