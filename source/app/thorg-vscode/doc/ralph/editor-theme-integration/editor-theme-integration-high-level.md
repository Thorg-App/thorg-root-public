# Editor Theme Integration

## Problem Statement
The WYSIWYG editor currently uses hardcoded CSS variables, making it tightly coupled to specific color values. We need a clean theming boundary where the editor consumes `ThemeProperties` (VSCode-agnostic), enabling Storybook testing, unit testing without VSCode, and future theme variants (Relaxed/Focused).

## Goals
- Add `EditorTheme` to `ThemeProperties` covering ALL 45 editor CSS variables
- Update mock themes with editor values for dev/test environments
- Update `createVSCodeTheme()` with VSCode variable mappings
- Create CSS variable injection hook for runtime theme application
- Wire up Storybook to use mock themes

## Non-Goals (Out of Scope)
- Theme resolution fallback layers (VSCode vars → theme-specific defaults → derived colors)
- User override settings
- Color derivation for missing VSCode values
- Theme variant system implementation (Relaxed/Focused modes)

## Solution Overview
Extend `ThemeProperties` with an `EditorTheme` sub-interface that maps to all editor CSS variables. The VSCode layer maps `--vscode-*` variables where equivalents exist, with hardcoded defaults (marked `#todo`) for editor-specific properties. A simple hook in the editor library injects theme values as CSS variables at runtime.

## User-Facing Behavior

- **Behavior: Editor Theming in VSCode**
  - GIVEN the user opens a note in the WYSIWYG editor
  - WHEN the VSCode theme provides color values
  - THEN the editor renders using those theme colors (where mappings exist)

- **Behavior: Editor Theming in Storybook**
  - GIVEN a developer views editor components in Storybook
  - WHEN the story renders with a mock theme
  - THEN the editor uses mock theme colors consistently

- **Behavior: Theme Switch**
  - GIVEN the user changes their VSCode theme
  - WHEN the theme CSS variables update
  - THEN the editor reflects the new theme colors

## Key Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Editor is VSCode-agnostic | Yes | Enables Storybook testing, unit testing, potential reuse |
| Theme boundary | `ThemeProperties.editor` | Single source of truth; editor consumes interface, not `--vscode-*` directly |
| CSS variable injection | Simple hook + `setProperty()` | Matches existing `ThorgResizable` pattern, KISS |
| Hook location | `thorg-wysiwyg-editor-ts` | Keeps editor self-contained and VSCode-agnostic |
| Unmapped VSCode properties | Hardcoded defaults with `#todo` | Defer derivation to future work, ship foundation now |
| Coverage | ALL 45 CSS variables | Complete interface enables future theme variants |

## Key Types & Interfaces

| Type/Interface | Purpose | Location | Key Fields/Methods |
|----------------|---------|----------|-------------------|
| `EditorTheme` | Root editor theme interface | `ThemeProperties.ts` | background, surfaceDark, text, heading, link, state, transclusion, table, typography, spacing, borders, transitions |
| `EditorTextTheme` | Text color variants | `ThemeProperties.ts` | color, secondary, muted |
| `EditorHeadingTheme` | Heading colors | `ThemeProperties.ts` | bright, secondary |
| `EditorLinkTheme` | Link colors | `ThemeProperties.ts` | color, hoverColor |
| `EditorStateTheme` | State indicators | `ThemeProperties.ts` | loadingColor, errorColor, errorBackground |
| `EditorTransclusionTheme` | Transclusion block styling | `ThemeProperties.ts` | borderColor, backgroundColor, headerBackground, cardBackground, accent |
| `EditorTableTheme` | Table styling | `ThemeProperties.ts` | colors, sizing, spacing |
| `EditorTypographyTheme` | Editor-specific fonts | `ThemeProperties.ts` | fontFamily, fontSizeSmall |
| `EditorSpacingTheme` | Editor-specific spacing | `ThemeProperties.ts` | xs, sm, md, contentPadding |
| `EditorBordersTheme` | Editor-specific borders | `ThemeProperties.ts` | radius, width |
| `EditorTransitionsTheme` | Editor-specific transitions | `ThemeProperties.ts` | duration |
| `useEditorThemeVariables` | CSS variable injection hook | `thorg-wysiwyg-editor-ts` | Sets CSS variables from EditorTheme |

## Components / Architecture

```
ThemeProperties (data-only interface)
    └── editor: EditorTheme
            ├── text, heading, link, state (colors)
            ├── transclusion, table (component-specific)
            └── typography, spacing, borders, transitions

createVSCodeTheme() [thorg-presentation]
    └── Returns ThemeProperties with editor mapped to --vscode-* vars
        (hardcoded defaults with #todo for unmapped)

mockLightTheme / mockDarkTheme [thorg-ui-test-tools]
    └── Concrete color values for editor property

useEditorThemeVariables(editor: EditorTheme) [thorg-wysiwyg-editor-ts]
    └── useEffect + setProperty() to inject CSS variables
```

## Approved Behavior Changes

None - no existing behaviors will be changed. This is purely additive:
- New interface properties (TypeScript)
- New mock theme properties
- New hook for CSS variable injection
- No runtime behavior changes until editor components consume the hook

## Success Criteria

- [ ] `EditorTheme` interface exists with all sub-interfaces in `ThemeProperties.ts`
- [ ] `ThemeProperties` includes `editor: EditorTheme`
- [ ] All existing exports from `thorg-core-data-only-ts` continue to work
- [ ] `mockLightTheme` includes valid `editor` values
- [ ] `mockDarkTheme` includes valid `editor` values (matching current CSS vars)
- [ ] `createVSCodeTheme()` returns `editor` with VSCode mappings (unmapped marked `#todo`)
- [ ] `useEditorThemeVariables()` hook exists in `thorg-wysiwyg-editor-ts`
- [ ] Editor Storybook stories wire up mock themes via the hook
- [ ] `npm run compile:core` succeeds
- [ ] `./compile.sh` succeeds
- [ ] **INVARIANT**: Existing user-facing behaviors NOT listed in "Approved Behavior Changes" SHALL remain unchanged
- [ ] **INVARIANT**: Tests that solidify existing user behavior SHALL NOT be deleted or modified without explicit approval

## Phases Overview

| Phase | Name | Summary |
|-------|------|---------|
| 01 | implementation | Create EditorTheme interface, update mock themes, VSCode mapping, create hook, wire Storybook |

See individual task file(s) in `./tasks/done/` for details.

Note: Single phase is appropriate as all work shares the same mental model (theme data structures) and touches a coherent set of related files.

## Open Questions (if any)

None - all requirements have been clarified.

## Callouts

- CSS variable count is 47 (not 45 as originally stated in spec). All 47 are covered.
- No editor Storybook stories exist yet — "Storybook wiring" was scoped to exporting the hook, not creating stories.
- Only ~6 of 47 properties have direct VSCode CSS variable equivalents; rest use hardcoded defaults marked `// #todo`.
- DRY_FIXER extracted 19 theme-independent layout values to `EditorThemeDefaults.ts` shared constants.
- `thorg-core-data-only-ts` now contains pure `const` data values (layout defaults) in addition to interfaces/types.

## Related Documentation

- `doc/theme/spec-editor-theme-integration.md` - Original detailed spec with CSS variable mappings
- `doc/theme/research-on-feasability-of-using-themes.md` - Feasibility research
- `libs/ui/thorg-wysiwyg-editor-ts/CLAUDE.md` - VSCode-agnostic principle
