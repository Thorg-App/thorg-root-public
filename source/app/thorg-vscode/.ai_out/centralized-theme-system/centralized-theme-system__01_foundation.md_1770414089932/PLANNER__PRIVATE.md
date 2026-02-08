# PLANNER Private Context -- Phase 01 Foundation

## Key Files Read (for future iterations)

- `ThemeProperties.ts`: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/theme/ThemeProperties.ts`
- `useEditorThemeVariables.ts`: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts`
- `useEditorThemeVariables.test.ts`: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts`
- Craft showcase: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/.ai_out/ux-design-cohesive-themes/design-approaches/1_craft-design-showcase.html`
- mockThemes: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts`
- EditorThemeDefaults: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/theme/EditorThemeDefaults.ts`

## Important Observations

1. **Mock themes are incomplete**: `mockDarkTheme` and `mockLightTheme` in `thorg-ui-test-tools` are missing many required ThemeProperties fields (core.backgrounds, core.borders, typography.fontFamilies, typography.headingFontSize, typography.lineHeights, state, editor.wikiLink, editor.state.warningColor/warningBackground, editor.blockquote, editor.code, editor.mark). This may or may not currently compile -- possible the TS compilation is lax, or these were very recently added.

2. **Dependency pattern**: The `@thorg/core-data-only` package uses `file:` protocol for local deps (e.g., `"@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts"`). The thorg-react-primitives library is at `libs/ui/thorg-react-primitives`, so the relative path from there to core-data-only is `../../core-shared/thorg-core-data-only-ts`.

3. **vitest + happy-dom**: thorg-react-primitives uses happy-dom environment for tests (configured in `vite.config.ts` line 9). This provides `document.documentElement.style.setProperty` support needed for testing the hook.

4. **No tsconfig path aliases needed**: The `@thorg/core-data-only` package resolves via node_modules (the `file:` protocol in package.json creates a symlink). No tsconfig path configuration is needed.

5. **Craft table values differ from defaults**: The Craft design uses different table layout values than `EDITOR_TABLE_LAYOUT_DEFAULTS`. For example: `controlSize: '24px'` (vs default `'20px'`), `controlBtnSize: '20px'` (vs default `'24px'` -- swapped!), `controlBorderRadius: '3px'` (vs default `'6px'`), `marginRight: '0'` (vs default `'20px'`), `borderRadius: '0'` (vs default `'8px'`), `outerBorderWidth: '0'` (vs default `'2px'`), etc. This is intentional -- Craft has a minimal/scholarly table aesthetic.

6. **47 existing editor CSS vars**: The exact list is in `useEditorThemeVariables.ts`. The new hook must produce these exact same CSS variable names for the editor section.

7. **New editor fields not in old hook**: The ThemeProperties interface has fields that the old `useEditorThemeVariables` hook does NOT set: `editor.wikiLink`, `editor.blockquote`, `editor.code`, `editor.mark`, `editor.state.warningColor`, `editor.state.warningBackground`. The new centralized hook should set these as additional editor CSS vars.

## CSS Variable Count Analysis

Exact count from the mapping:
- Core: 14 variables
- Typography: 19 variables
- State (required): 5 variables
- State (optional success): 2 variables
- Input: 6 variables
- Spacing: 4 variables
- Error: 2 variables
- Transitions: 2 variables
- Borders: 2 variables
- Minimap: 4 variables
- Edge: 6 variables
- Editor (existing 47): 47 variables
- Editor (new): 15 variables
- Design Extensions (optional): 10 variables
- Total required: 126 variables
- Total optional: 12 variables
- Grand total: 138 variables

## Plan Status
- Plan written to PLANNER__PUBLIC.md
- Flagged mock theme incompleteness as #QUESTION_FOR_HUMAN
- Recommended using PreSetThemes.Craft as primary test fixture to avoid mock theme issues
