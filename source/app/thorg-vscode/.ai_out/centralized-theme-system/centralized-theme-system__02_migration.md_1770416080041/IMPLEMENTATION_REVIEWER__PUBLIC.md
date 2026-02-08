# Phase 02: Migration & Cleanup -- Implementation Review

## Summary

Phase 02 migrates all components from `theme` prop + inline styles to CSS variable consumption (`var(--thorg-*)`), removes old theme code (`useEditorThemeVariables`, `useVSCodeTheme`, `createVSCodeTheme`, `WriteVSCodeThemeDevSubCommand`), and wires up `PreSetThemes.Craft` as the active theme via the centralized `useApplyThemeVariables` hook.

**Overall assessment**: The implementation is correct, complete, and well-executed. All acceptance criteria are met. The compile chain (`./compile.sh`) and full test suite (`npm run test` -- 846 tests) pass. File deletions are verified, no orphaned source imports remain, and CSS variable names are consistent with what `useApplyThemeVariables` sets. The code follows project standards (DRY, SRP, KISS).

---

## Verification Results

| Check | Result |
|-------|--------|
| `./sanity_check.sh` | PASS |
| `./compile.sh` | PASS |
| `npm run test` | PASS (846 tests, 33 test files) |
| All 8 files deleted (source) | VERIFIED -- no source files remain |
| No orphaned imports of deleted modules | VERIFIED -- no `.ts`/`.tsx` source imports found |
| No `styling/theme.types` imports | VERIFIED -- all updated to `@thorg/core-data-only` |

### File Deletion Verification

| File | Deleted? |
|------|----------|
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts` | YES |
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts` | YES |
| `thorg-presentation/src/styling/vscodeTheme.ts` | YES |
| `thorg-presentation/src/styling/theme.types.ts` | YES |
| `webview/thorg/hook/useVSCodeTheme.ts` | YES |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts` | YES |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.ts` | YES |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.test.ts` | YES |

### Acceptance Criteria Check

| Criterion | Met? | Notes |
|-----------|------|-------|
| `useEditorThemeVariables` and test file deleted | YES | |
| `vscodeTheme.ts` and `useVSCodeTheme.ts` deleted | YES | |
| `webview/thorg/index.tsx` uses `useApplyThemeVariables(PreSetThemes.Craft)` | YES | Imported from `@thorg/presentation` (re-export) |
| Editor `DevBootstrapApp.tsx` uses `useApplyThemeVariables(PreSetThemes.Craft)` | YES | Imported from `thorg_thorg-react-primitives` |
| `ThorgMainWebview` uses CSS vars, `theme` prop removed | YES | CSS vars in inline styles + CSS module |
| `ThorgResizable.Group` no longer has ad-hoc CSS var injection | YES | `useEffect` removed, CSS module updated |
| `ReactFlowPoc` and `ReactFlowContainer` use CSS vars | YES | CSS vars for DOM styles, `PreSetThemes.Craft` for SVG/canvas |
| No component imports/passes `theme: ThemeProperties` for styling (migrated components) | YES | Out-of-scope QuickQuery components still use `theme` prop -- correct |
| `./compile.sh` succeeds | YES | |
| `npm run test` passes | YES | 846 tests |

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

None.

---

## Suggestions

### 1. Minor: CSS variable name for error display in ThorgMainWebview

In `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx` (line 168), the error state uses `var(--thorg-state-error-color)`. The task specification said to map `theme.error.color || theme.core.textColor` to `var(--thorg-error-color)`.

- `--thorg-state-error-color` maps to `theme.state.errorColor`
- `--thorg-error-color` maps to `theme.error.color` (the legacy error field)

In the Craft theme, both values are identical (`#cf6679`). In the mock themes, `state.errorColor` and `error.color` also have similar/identical values. So this is functionally correct and not a regression. The `--thorg-state-error-color` naming is arguably more semantically appropriate since the component is displaying an error state message. No action required unless you want strict adherence to the plan's variable mapping.

### 2. Minor: Stale build artifacts for deleted files

The `dist/` and `out/` directories still contain compiled artifacts for the deleted `WriteVSCodeThemeDevSubCommandUtils*` files. These are gitignored build outputs and will be cleaned on a full rebuild. Not a source code issue, just cosmetic.

### 3. DRY opportunity: Repeated inline styles in ThorgMainWebview.tsx

In `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx`, lines 147-155 and 161-169 have nearly identical inline style objects for the "waiting" and "error" states (full-height centered flex container with theme CSS vars). This is a minor DRY opportunity -- a shared CSS class in the module or an extracted style constant could reduce this duplication. Not blocking, and the duplication is localized (same file, same component).

### 4. Noted Deviation: `thorg-react-primitives/package.json` exports changed to `dist/`

The implementor changed the `exports` field in `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-react-primitives/package.json` from `./src/index.ts` to `./dist/index.js`. This is **appropriate** and **necessary**: the original `./src/index.ts` export works with Vite (which can process TS directly) but not with webpack (used by the webview compile step). The `./dist/index.js` export is consistent with the pattern used by `thorg-react-flow/package.json`. The build step (`tsc -b && vite build`) produces the `dist/` files.

### 5. Storybook decorator: unused imports in ThorgMainWebview.stories.tsx

In `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.stories.tsx`, both `mockDarkTheme` and `mockLightTheme` are imported from `thorg_thorg-ui-test-tools` (line 3). These are used only for story `parameters.backgrounds` values, which is valid. However, `useApplyThemeVariables` and `PreSetThemes` are imported from `thorg_thorg-react-primitives` (line 4) instead of `@thorg/presentation`. This works because `thorg-presentation` depends on `thorg-react-primitives`. Since stories are within the `thorg-presentation` package itself, importing from the internal dependency is acceptable. Just noting this is a different import path than what the webview uses.

---

## Documentation Updates Needed

None required. The high-level design document and task file accurately describe the state of the codebase after this migration. CLAUDE.md files for affected libraries have been updated appropriately (as seen in the `thorg-wysiwyg-editor-ts/CLAUDE.md` and `thorg-react-primitives/CLAUDE.md` content).

---

## VERDICT: APPROVED

The implementation is correct, complete, follows project standards, and all acceptance criteria are verified. No blocking issues found. The suggestions above are optional improvements.
