# Centralized Theme System

## Problem Statement
The current theme system is fragmented: the editor has its own CSS variable hook (`useEditorThemeVariables`), other components use inline styles via `theme` prop passing, and the VSCode theme mapping (`vscodeTheme.ts`) is a dead end with ~15 hardcoded TODOs. This results in scattered theme logic, prop drilling, and inconsistent styling approach across components.

## Goals
- Single centralized hook (`useApplyThemeVariables`) in `thorg-react-primitives` that sets ALL CSS variables from `ThemeProperties`
- Concrete `PreSetThemes.Craft` theme constant in `thorg-react-primitives` with complete Craft design values
- All components consume CSS variables (`var(--thorg-*)`) instead of inline styles or prop-based styling
- Clean break from VSCode theme mapping (`vscodeTheme.ts`, `useVSCodeTheme`)

## Non-Goals (Out of Scope)
- User custom theme merging / deep merge
- Other design themes (Terminal, Nord, Synthwave, etc.)
- User-facing theme selection UI/setting
- Renaming `thorg-react-primitives` to `thorg-ui-common`
- Changes to `ThemeProperties` interface itself (it's comprehensive enough for Craft)

## Solution Overview
Create a centralized React hook in `thorg-react-primitives` that takes a `ThemeProperties` object and sets all corresponding CSS custom properties on `:root`. Provide `PreSetThemes.Craft` as the first concrete theme. Migrate all existing components from `theme` prop + inline styles to CSS variable consumption. Remove the old VSCode theme mapping and editor-specific theme hook.

## User-Facing Behavior

- **Behavior: Craft Theme Rendering**
  - GIVEN the Thorg webview is loaded
  - WHEN the app renders
  - THEN all UI elements display with the Craft design theme (dark background `#1a1b1e`, serif prose font Charter, scholarly blue accents `#6b8cce`)

- **Behavior: Consistent Theme Across Components**
  - GIVEN the centralized hook has applied CSS variables
  - WHEN any component (editor, resizable panels, graph, main webview) renders
  - THEN it uses CSS variables for all styling (no inline theme styles from props)

- **Behavior: Editor DevBootstrap Uses Craft Theme**
  - GIVEN the editor DevBootstrapApp is loaded in standalone mode
  - WHEN it initializes
  - THEN it uses `PreSetThemes.Craft` via the centralized hook

## Key Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Hook location | `thorg-react-primitives` | Will become `thorg-ui-common`; Purple layer (React, no NodeJS); already depended on by `thorg-wysiwyg-editor-ts` |
| PreSetThemes location | `thorg-react-primitives` | Co-locate with the hook that consumes it; not pure data-only since it's tied to the CSS var application strategy |
| New dependency | `thorg-react-primitives` → `@thorg/core-data-only` | Green → Purple dependency is allowed. Needed for `ThemeProperties` type access |
| VSCode theme mapping | Remove (`vscodeTheme.ts`, `useVSCodeTheme`) | Clean break. Old approach was incomplete (~15 TODOs). Will be redesigned later |
| `useEditorThemeVariables` | Remove | Centralized hook replaces it. Editor DevBootstrap uses centralized hook instead |
| `theme` prop on components | Remove after migration | Components use CSS vars instead of prop-based inline styles |
| CSS variable naming | `--thorg-{category}-{property}` | Extends existing `--thorg-editor-*` and `--thorg-table-*` conventions. Categories: `core`, `typo`, `input`, `state`, `spacing`, `border`, `minimap`, `edge`, `editor`, `table`, `ext` |
| Required vs optional vars | Required: always set. Optional (`designExtensions`): only set if present | Per `approach-for-theme-setting.md`. CSS for optional vars MUST use fallbacks |
| Craft theme values source | `1_craft-design-showcase.html` | Reference design showcase with complete color palette, fonts, and spacing |

## Key Types & Interfaces

| Type/Interface | Purpose | Location | Key Fields/Methods |
|----------------|---------|----------|-------------------|
| `PreSetThemes` | Static class holding preset theme constants | `thorg-react-primitives/src/theme/PreSetThemes.ts` | `static readonly Craft: ThemeProperties` |
| `useApplyThemeVariables` | Hook: ThemeProperties → CSS custom properties on `:root` | `thorg-react-primitives/src/theme/useApplyThemeVariables.ts` | `(theme: ThemeProperties) => void` |

## Components / Architecture

```
ThemeProperties (from @thorg/core-data-only)
        |
        v
PreSetThemes.Craft (concrete theme in thorg-react-primitives)
        |
        v
useApplyThemeVariables(theme) (hook in thorg-react-primitives)
        |
        v
CSS Custom Properties on :root (--thorg-core-*, --thorg-editor-*, etc.)
        |
        v
All components consume via var(--thorg-*) in CSS/style objects
```

**Libraries affected:**
- `thorg-react-primitives` — new hook + PreSetThemes (Phase 01)
- `thorg-wysiwyg-editor-ts` — remove `useEditorThemeVariables`, update DevBootstrap (Phase 02)
- `thorg-presentation` — remove `vscodeTheme.ts`, migrate components (Phase 02)
- `webview/` — update entry point, remove `useVSCodeTheme` (Phase 02)
- `thorg-react-flow` — migrate from inline styles (Phase 02)

## Approved Behavior Changes

| Existing Behavior | Approved Change | Approval Note |
|-------------------|-----------------|---------------|
| VSCode theme dynamically reads `--vscode-*` CSS variables | Replaced with fixed Craft theme via `PreSetThemes.Craft` | Engineer approved: "clean break from the vsCodeTheme file" |
| `useEditorThemeVariables` sets 47 editor CSS vars | Removed; centralized hook sets ALL CSS vars including editor ones | Engineer approved: "Removed — centralized hook fully replaces it" |
| Components receive `theme` prop and apply inline styles | Components use CSS variables; `theme` prop removed | Engineer approved: "Migrate" |
| Editor DevBootstrap uses `mockDarkTheme`/`mockLightTheme` | Uses `PreSetThemes.Craft` via centralized hook | Engineer approved as part of DevBootstrap update |

## Success Criteria
- [x] `useApplyThemeVariables` hook sets all CSS vars from `ThemeProperties` (required fields always, optional only if present) *(Phase 01)*
- [x] `PreSetThemes.Craft` holds complete Craft design values (from showcase HTML) *(Phase 01)*
- [x] Craft theme renders correctly across all components *(Phase 02)*
- [x] No components use inline theme styles (all use `var(--thorg-*)`) *(Phase 02)*
- [x] `useEditorThemeVariables` removed from `thorg-wysiwyg-editor-ts` *(Phase 02)*
- [x] `vscodeTheme.ts` and `useVSCodeTheme` removed *(Phase 02)*
- [x] `theme` prop removed from migrated components *(Phase 02)*
- [x] `./compile.sh` succeeds *(Phase 02)*
- [x] `npm run test` passes *(Phase 02)*
- [x] **INVARIANT**: Existing user-facing behaviors NOT listed in "Approved Behavior Changes" SHALL remain unchanged *(Phase 02)*
- [x] **INVARIANT**: Tests that solidify existing user behavior SHALL NOT be deleted or modified without explicit approval *(Phase 02)*

## Phases Overview

| Phase | Name | Summary |
|-------|------|---------|
| 01 | Foundation | Create `useApplyThemeVariables` hook and `PreSetThemes.Craft` in `thorg-react-primitives` with tests |
| 02 | Migration & Cleanup | Remove old theme code, migrate all components to CSS vars, remove `theme` prop drilling |

See individual task files in `./tasks/` for details (completed phases moved to `./tasks/done/`).

## Callouts

- **`thorg-react-primitives` exports field change**: `package.json` `exports` was changed from `src` to `dist` entry points for webpack compatibility. The dev server still uses `src` directly via Vite, but consuming libraries (via webpack in `thorg-vscode`) resolve the `dist` build output.
- **`PreSetThemes.Craft` coupling in `ReactFlowContainer`**: `ReactFlowContainer` directly imports `PreSetThemes.Craft` to read specific theme values for SVG/canvas rendering (React Flow nodes use inline JS style objects, not CSS classes). This is intentional -- React Flow's API requires JS objects, not CSS class names.
- **`StatusPanel` component (DRY fix)**: Extracted to `thorg-react-primitives/src/components/StatusPanel/` from duplicated status/connection indicator UI across `ThorgMainWebview` and `ReactFlowPoc`. Both now consume `StatusPanel` from the shared library.
- **Pre-existing compile failure at `compile:test-tools` (resolved)**: The `mockThemes.ts` missing fields issue was fixed during Phase 02.
- No other special callouts. All migrations completed as expected.
