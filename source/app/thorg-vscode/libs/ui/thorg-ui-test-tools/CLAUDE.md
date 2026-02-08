# thorg-ui-test-tools

## Layer Classification
**Purple** (React-compatible, NodeJS-free)

## Purpose
Shared test utilities for UI libraries. Contains mock theme data used by tests and Storybook stories.

## Dependencies
- **Depends on:** `@thorg/core-data-only`
- **Depended on by (devDep):** `thorg-react-flow`, `thorg-presentation`, `thorg-wysiwyg-editor-ts`
- **MUST NOT depend on:** NodeJS libraries (runs in browser context)

## Exports
- `mockLightTheme` - Mock light theme implementing `ThemeProperties`
- `mockDarkTheme` - Mock dark theme implementing `ThemeProperties`

## Notes
- This is a devDependency for consumers (test-only code)
- No build step required; uses bundler mode with direct TS imports
