# Wire up useEditorThemeVariables in DevBootstrapApp

## What was done

Wired the `useEditorThemeVariables` hook into the `DevBootstrapApp` component so that editor theme CSS variables are applied during local development using mock theme data.

## Changes

**File modified:** `libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevBootstrapApp.tsx`

- Added import of `mockDarkTheme` from `thorg_thorg-ui-test-tools`
- Added import of `useEditorThemeVariables` from `../../hooks/useEditorThemeVariables` (internal import within the library)
- Added hook call `useEditorThemeVariables(mockDarkTheme.editor)` in the component body

## Verification

- Full compilation (`compile.sh`): passed
- Wysiwyg editor library tests (`vitest run`): 40 test files, 652 tests -- all passed
- Includes `DevBootstrapApp.test.tsx` (12 tests) and `useEditorThemeVariables.test.ts` (11 tests)

## Commit

`305275a4f` - Wire up useEditorThemeVariables in DevBootstrapApp with mock dark theme
