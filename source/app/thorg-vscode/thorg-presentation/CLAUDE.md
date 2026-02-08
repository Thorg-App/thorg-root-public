## thorg-presentation

View-specific, VSCode-agnostic layer for **React** components.

### Layer Classification
**Purple** (React-dependent, NodeJS-free)

### Dependencies
- **Depends on:**
  - `thorg-core-shared-ts` - core shared utilities
  - `thorg-react-primitives` - theme hook, preset themes, shared UI components (`StatusPanel`)
  - React
- **Depended on by:** `thorg-vscode/webview`
- **MUST NOT depend on:** NodeJS libraries (runs in browser context)

### Purpose
- Uses CSS modules for styling
- VSCode-agnostic presentation components
- Re-exports `useApplyThemeVariables` and `PreSetThemes` from `thorg-react-primitives` (convenience for webview consumers)
- `styling/resolvedVSCodeTheme/` -- Resolves VSCode CSS variables into typed `ResolvedVSCodeTheme` data structure via `VSCodeThemeResolver`. Webview-only (uses `getComputedStyle`).

### Testing
- vitest for unit tests
- storybook for showcasing components
