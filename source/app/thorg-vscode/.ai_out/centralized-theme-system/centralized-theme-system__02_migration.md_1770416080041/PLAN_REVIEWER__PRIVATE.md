# Plan Review -- Private State

## Review Methodology

1. Read plan, task spec, high-level design, and Phase 01 hook output.
2. Read every source file referenced in the plan to verify accuracy.
3. Cross-referenced CSS variable names between plan and `useApplyThemeVariables.ts`.
4. Grep-verified import counts and dependency chains.
5. Checked webpack config and tsconfig for the webview to understand module resolution.
6. Verified the root `package.json` workspaces and `node_modules` for `thorg-react-primitives`.

## Key Findings

### Blocker: Webview Module Resolution

Evidence chain:
- `thorg_thorg-react-primitives` NOT in root `package.json` workspaces (line 24-35)
- NOT in root `node_modules/` (bash check: NOT_FOUND)
- NOT in webpack aliases (webpack.config.js line 175-178: only has `@thorg/kotlin-core-shared`)
- NOT in `webview/tsconfig.json` references (only has core-shared, core, presentation, vscode-shared)
- IS available in `thorg-wysiwyg-editor-ts` via `file:../thorg-react-primitives` in its package.json

The safest fix is re-exporting from `@thorg/presentation` since:
- `thorg-presentation` IS in root workspaces
- `thorg-presentation` IS in webview tsconfig references
- Adding thorg-react-primitives as dependency to thorg-presentation (already in plan Phase 2.5) makes it transitively available

### Blocker: MiniMap and Background React Flow Props

Evidence: React Flow v12 MiniMap `nodeColor` callback is used in SVG canvas rendering. The return value is used directly as a fill color, not as a CSS property value. CSS variables do not resolve in this context.

The plan correctly identified this pattern for EdgeStyleProvider but missed it for MiniMap `nodeColor`, `maskColor`, and Background `color`.

### File Deletion Accuracy

Plan says 6 files to delete (Section 8). Actual count should be 8:
1. `useEditorThemeVariables.ts` (listed)
2. `useEditorThemeVariables.test.ts` (listed)
3. `vscodeTheme.ts` (listed)
4. `theme.types.ts` (listed)
5. `useVSCodeTheme.ts` (listed)
6. `WriteVSCodeThemeDevSubCommand.ts` (listed)
7. `WriteVSCodeThemeDevSubCommandUtils.ts` (MISSING from table)
8. `WriteVSCodeThemeDevSubCommandUtils.test.ts` (MISSING from table)

### CSS Variable Name Verification (all correct)

| Source Property | Plan's CSS Var | Hook Line | Verified |
|----------------|---------------|-----------|----------|
| theme.core.backgroundColor | --thorg-core-bg | 12 | YES |
| theme.core.textColor | --thorg-core-text-color | 13 | YES |
| theme.core.borderColor | --thorg-core-border-color | 18 | YES |
| theme.core.highlightBackgroundColor | --thorg-core-highlight-bg | 16 | YES |
| theme.input.backgroundColor | --thorg-input-bg | 56 | YES |
| theme.input.textColor | --thorg-input-text-color | 57 | YES |
| theme.input.borderColor | --thorg-input-border-color | 59 | YES |
| theme.typography.fontFamily | --thorg-typo-font-family | 28 | YES |
| theme.typography.fontSize.small | --thorg-typo-font-size-small | 32 | YES |
| theme.typography.fontWeight.medium | --thorg-typo-font-weight-medium | 41 | YES |
| theme.error.color | --thorg-error-color | 70 | YES |
| theme.minimap.background | --thorg-minimap-bg | 82 | YES |
| theme.minimap.slider.background | --thorg-minimap-slider-bg | 83 | YES |
| theme.minimap.foregroundOpacity | --thorg-minimap-fg-opacity | 85 | YES |

### Import Count Verification

Grep for `import.*from.*theme\.types` in thorg-presentation/src returned 14 results.
Plan says 13 (excluding ThorgMainWebview.types.ts which is handled separately in 5a).
Actual: 14 total = 1 (ThorgMainWebview.types.ts, handled in 5a) + 1 (ThorgResizable.types.ts, handled in 5c) + 12 (remaining).
Plan lists 13 in section 5f, including ThorgResizable.types.ts which is "already handled in 5c".
So all 14 are accounted for, the "13" is just a count that includes an already-handled file. Minor.

## Decision Record

- VERDICT: NEEDS ITERATION (2 blockers, 1 major concern with file list)
- The plan is otherwise solid. Iteration should be quick and focused.
