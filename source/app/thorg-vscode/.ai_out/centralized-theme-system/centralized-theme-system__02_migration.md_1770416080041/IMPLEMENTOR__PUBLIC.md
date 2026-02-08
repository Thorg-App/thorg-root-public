# Phase 02 Implementation -- All Sub-phases (2.1 through 2.7)

## Summary

Implemented all sub-phases of the centralized theme system Phase 02 migration. All components migrated from `theme` prop + inline styles to CSS variable consumption (`var(--thorg-*)`). Old theme code deleted. Full compile chain and all tests pass.

---

## Phase A (Sub-phases 2.1, 2.2, 2.3) -- Previously Completed

### Sub-phase 2.1: Fix mockThemes.ts
**Commit**: `Phase 02.1: Fix mockThemes.ts with all missing ThemeProperties fields`
- Added all missing required fields to `mockLightTheme` and `mockDarkTheme`
- Changed to `satisfies ThemeProperties` for compile-time safety

### Sub-phase 2.2: Remove useEditorThemeVariables, update DevBootstrapApp
**Commit**: `Phase 02.2: Remove useEditorThemeVariables, update DevBootstrapApp`
- Deleted `useEditorThemeVariables.ts` and its test
- Updated DevBootstrapApp to use `useApplyThemeVariables(PreSetThemes.Craft)`
- Removed theme toggle, dark/light state

### Sub-phase 2.3: Migrate thorg-react-flow components
**Commit**: `Phase 02.3: Migrate thorg-react-flow from theme prop to CSS variables`
- Removed `theme` prop from `ReactFlowPoc` and `ReactFlowContainer`
- Node styles use CSS var strings; edge/minimap/background use `PreSetThemes.Craft` resolved values
- Created `thorg-react-primitives/tsconfig.lib.json` for project references

---

## Phase B (Sub-phases 2.4, 2.5, 2.6, 2.7) -- This Implementation

### Sub-phase 2.4: Migrate thorg-presentation components
**Commit**: `Phase 02.4: Migrate thorg-presentation to centralized CSS variables`

#### Files Deleted
| File | Reason |
|------|--------|
| `thorg-presentation/src/styling/vscodeTheme.ts` | Clean break from VSCode theme mapping. Anchor point `anchor_point.a0F7mmdgr9f99D0AcAycp6ux` removed. |
| `thorg-presentation/src/styling/theme.types.ts` | Re-export barrel removed; all importers updated to `@thorg/core-data-only` |

#### Files Modified
| File | Change |
|------|--------|
| `thorg-presentation/package.json` | Added `thorg_thorg-react-primitives` dependency |
| `thorg-presentation/tsconfig.json` | Added paths mapping and project reference for `thorg-react-primitives` |
| `thorg-presentation/src/index.ts` | Removed old exports, added re-exports for `useApplyThemeVariables` and `PreSetThemes` |
| `ThorgMainWebview.types.ts` | Removed `theme: ThemeProperties` from props interface |
| `ThorgMainWebview.tsx` | Removed `theme` from props, replaced all inline styles with CSS vars |
| `ThorgMainWebview.module.css` | Added `background-color`, `border-color`, `color` CSS vars to `.panelContent` |
| `ThorgMainWebview.stories.tsx` | Removed `theme` from args, added `WithCraftTheme` decorator |
| `ThorgResizable.types.ts` | Removed `theme?: ThemeProperties` from Group/Panel/Handle interfaces |
| `ThorgResizable.tsx` | Removed `theme` from all props, removed entire `useEffect` that set 4 CSS vars |
| `ThorgResizable.module.css` | Updated CSS var names: `--thorg-border-color` to `--thorg-core-border-color`, `--thorg-accent-color` to `--thorg-core-highlight-bg`, `--thorg-accent-color-active` to `--thorg-input-border-color`, `--thorg-text-color` to `--thorg-core-text-color` |
| 12 QuickQuery/QuickSearch files | Changed import from `../styling/theme.types` to `@thorg/core-data-only` |

#### Verification
- `npm run compile:presentation` passes
- `npm run test:presentation` passes

---

### Sub-phase 2.5: Update webview entry point
**Commit**: `Phase 02.5: Update webview entry point to centralized theme hook`

#### Files Deleted
| File | Reason |
|------|--------|
| `webview/thorg/hook/useVSCodeTheme.ts` | Replaced by centralized hook |

Note: `webview/thorg/hook/` directory still contains `useVSCodeApi.ts` and `useWebviewInitData.ts` -- not deleted.

#### Files Modified
| File | Change |
|------|--------|
| `webview/thorg/index.tsx` | Replaced `useVSCodeTheme()` with `useApplyThemeVariables(PreSetThemes.Craft)` from `@thorg/presentation`. Replaced inline theme styles with CSS vars. Removed `theme` prop from `<ThorgMainWebview>`. |

#### Verification
- `npm run compile:webview` passes

---

### Sub-phase 2.6: Delete WriteVSCodeThemeDevSubCommand
**Commit**: `Phase 02.6: Delete WriteVSCodeThemeDevSubCommand`

#### Files Deleted
| File | Reason |
|------|--------|
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts` | Uses deleted `createVSCodeTheme`. Anchor point `anchor_point.TkOZxPTdaljypz7vvyy1nQrC` removed. |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.ts` | Utils for deleted command |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.test.ts` | Tests for deleted command utils |

#### Files Modified
| File | Change |
|------|--------|
| `src/vscode/commands/dev/RunDevSubCommand.ts` | Removed import and registration of `WriteVSCodeThemeDevSubCommand` |
| `libs/ui/thorg-react-primitives/package.json` | Fixed exports to point to `dist/` (was pointing to `src/` which webpack cannot resolve) |

#### Verification
- Full `npm run compile` passes

---

### Sub-phase 2.7: Final verification and cleanup
**Commit**: `Phase 02.7: Final verification and stale comment cleanup`

#### Verification Results
- `./compile.sh` -- PASSES
- `npm run test` -- PASSES

#### Orphaned Import Search
| Search Term | Result |
|-------------|--------|
| `useEditorThemeVariables` | Only in comments and `.ai_out/` docs. No imports. |
| `useVSCodeTheme` | Only in `.ai_out/` and `doc/` files. No imports. |
| `createVSCodeTheme` | Only in JSDoc comments (cleaned up) and `.ai_out/` docs. No imports. |
| `vscodeTheme` (as import) | None in source `.ts` files |
| `styling/theme.types` | Only in `.ai_out/` and `doc/` files. No imports. |
| `WriteVSCodeThemeDevSubCommand` | Only in `.ai_out/` and `doc/` files. No source references. |

#### JSDoc Comment Cleanup
- `mockThemes.ts` -- Removed stale reference to `createVSCodeTheme` and `WriteVSCodeThemeToFile`
- `ThemeProperties.ts` -- Updated reference to point to `PreSetThemes.Craft`
- `EditorThemeDefaults.ts` -- Updated reference to point to `PreSetThemes.Craft`

---

## Decisions & Deviations (Phase B)

| Decision | Rationale |
|----------|-----------|
| Fixed `thorg-react-primitives/package.json` exports to point to `dist/` | The original `exports` field pointed to `./src/index.ts` which works for Vite but not webpack (used by the webview compile step). Changed to `./dist/index.js` + `./dist/index.d.ts` matching the pattern used by `thorg-react-flow`. |
| Added `WithCraftTheme` decorator to ThorgMainWebview stories | Since `theme` prop was removed, stories need the centralized CSS vars applied. Used a React decorator that calls `useApplyThemeVariables(PreSetThemes.Craft)`. |
| Used `import type { ThemeProperties }` for out-of-scope files | QuickQuery/QuickSearch files only need `ThemeProperties` as a type, so used `import type` for clean imports from `@thorg/core-data-only`. |

## Summary of All Deleted Files (Phase 02 complete)

| File | Phase |
|------|-------|
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts` | 2.2 |
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts` | 2.2 |
| `thorg-presentation/src/styling/vscodeTheme.ts` | 2.4 |
| `thorg-presentation/src/styling/theme.types.ts` | 2.4 |
| `webview/thorg/hook/useVSCodeTheme.ts` | 2.5 |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts` | 2.6 |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.ts` | 2.6 |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.test.ts` | 2.6 |

## Anchor Points Removed

| Anchor Point | File | Reason |
|---|---|---|
| `anchor_point.a0F7mmdgr9f99D0AcAycp6ux` | `vscodeTheme.ts` | Entire file deleted (clean break from VSCode theme mapping) |
| `anchor_point.TkOZxPTdaljypz7vvyy1nQrC` | `WriteVSCodeThemeDevSubCommand.ts` | Entire file deleted (command used deleted `createVSCodeTheme`) |
