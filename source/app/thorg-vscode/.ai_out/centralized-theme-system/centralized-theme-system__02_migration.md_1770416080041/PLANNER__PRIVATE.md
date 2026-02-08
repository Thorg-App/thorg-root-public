# PLANNER PRIVATE STATE -- Phase 02 Migration

## Iteration History

### Iteration 1 -> Iteration 2 (Review Feedback)
Three issues addressed:
1. **BLOCKER 1 (Webview cannot import `thorg_thorg-react-primitives`)**: Fixed by having `thorg-presentation/src/index.ts` re-export `useApplyThemeVariables` and `PreSetThemes`. Webview imports from `@thorg/presentation` (already resolved). Zero infrastructure changes.
2. **BLOCKER 2 (MiniMap/Background props need resolved color values)**: Fixed in Phase 2.3. MiniMap `nodeColor`/`maskColor` and Background `color` now use `PreSetThemes.Craft` resolved values, same pattern as EdgeStyleProvider. CSS var strings only for DOM `style` props.
3. **Major (WriteVSCodeThemeDevSubCommand deletion incomplete)**: Fixed in Phase 2.6. Now lists all 3 files (command, utils, utils test) and explicitly names `RunDevSubCommand.ts` for registration cleanup.

Additional reviewer feedback incorporated:
- Styling directory won't be empty after deletions (global.css, flexUtils.module.css remain). Updated Phase 2.7.
- File count corrected to ~14 (was 13).
- Anchor point removals documented in Phase 2.4 (vscodeTheme.ts) and Phase 2.6 (WriteVSCodeThemeDevSubCommand.ts).
- Phase 2.3 (editor-variables.css comment) folded into Phase 2.2 to reduce phase count.
- DevBootstrapApp.css cleanup for toggle styles noted in Phase 2.2.
- Border template literal migration in getNodeStyle() explicitly called out.
- `useMemo` dependency array note: PreSetThemes.Craft is module-level constant, not needed in deps.
- `npm install` note: plan already has it in Phase 2.4 (after both package.json changes in 2.3 and 2.4).
- Old Phase 2.3 (editor-variables.css) merged into Phase 2.2. Old Phases 2.4-2.8 renumbered to 2.3-2.7.
- Old Risk 3 (webview dependency) removed since fix is now explicit (re-export via @thorg/presentation).

## Research Findings

### Compilation Order (from `package.json` compile script)
```
asgard-core-shared -> core-data-only -> core-shared -> core -> vscode-shared
  -> test-tools -> react-flow -> presentation -> webview -> webpack
```
This means changes must flow in this order. test-tools first, then react-flow, then presentation, then webview.

### Missing Fields in mockThemes.ts (Pre-existing Issue)
Both `mockLightTheme` and `mockDarkTheme` in `thorg-ui-test-tools` are missing these required fields from `ThemeProperties`:

**On `core`**:
- `backgrounds: BackgroundTiersTheme` (page, surface, elevated, code)
- `borders: BorderTiersTheme` (muted, default, emphasis)

**On `typography`**:
- `fontFamilies: FontFamilyTheme` (prose, heading, mono)
- `headingFontSize: HeadingFontSizeTheme` (h1-h6)
- `lineHeights: LineHeightTheme` (tight, normal, relaxed)

**Top-level**:
- `state: StateColorsTheme` (errorColor, errorBackground, warningColor, warningBackground, loadingColor)

**On `editor.state`**:
- `warningColor: string`
- `warningBackground: string`

**On `editor`**:
- `wikiLink: EditorWikiLinkTheme` (color, hoverColor, backgroundColor, hoverBackgroundColor, brokenColor)
- `blockquote: EditorBlockquoteTheme` (borderColor, backgroundColor, textColor)
- `code: EditorCodeTheme` (background, textColor, borderColor)
- `mark: EditorMarkTheme` (backgroundColor, textColor)

### Dependency Graph for `theme` Prop
```
webview/index.tsx
  -> ThorgMainWebview (theme)
    -> ThorgResizable.Group (theme)
    -> ThorgResizable.Panel (theme)
    -> ThorgResizable.Handle (theme)
    -> ReactFlowPoc (theme)
      -> ReactFlowContainer (theme)
        -> EdgePatterns (theme)
        -> EdgeStyleProvider (theme in constructor)
```

### CSS Variable Name Mapping (ThorgResizable)
ThorgResizable.Group sets 4 custom CSS vars via useEffect that don't match centralized hook names:
- `--thorg-border-color` = theme.core.borderColor -> centralized: `--thorg-core-border-color`
- `--thorg-accent-color` = theme.core.highlightBackgroundColor -> centralized: `--thorg-core-highlight-bg`
- `--thorg-accent-color-active` = theme.input.borderColor -> centralized: `--thorg-input-border-color`
- `--thorg-text-color` = theme.core.textColor -> centralized: `--thorg-core-text-color`

The `.module.css` file references these 4 vars in ~10 selectors. All must be updated.

### EdgeStyleProvider Complexity
`EdgeStyleProvider` has a 3-class hierarchy:
- `EdgeStyleProvider` (facade)
- `BaseEdgeStyleProviderL0` (base styles per relationship type)
- `ComposedStyleProviderL1` (modifier composition)

All take `ThemeProperties` in constructor. They read `theme.edge.stroke.*`, `theme.edge.pattern.*`, `theme.edge.decorationShadow`. These are used to produce React Flow edge config objects with color strings.

For this phase: Use `PreSetThemes.Craft` internally in `ReactFlowContainer` for edge styling. Do not refactor the edge styling classes.

### React Flow Props Requiring Resolved Color Values
Key finding from review: MiniMap `nodeColor` (callback for canvas), `maskColor` (SVG mask), and Background `color` (SVG) all bypass CSS cascade. They need resolved color strings, not `var()` references. Same approach as EdgeStyleProvider: use `PreSetThemes.Craft` directly.

### `createVSCodeTheme` Consumers
1. `webview/thorg/hook/useVSCodeTheme.ts` (DELETE)
2. `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts` (DELETE)

### `theme.types.ts` Consumers (~14 files in thorg-presentation)
All do: `import { ThemeProperties } from '../../../styling/theme.types'` (or similar relative path).
These are mostly QuickQuery/QuickSearch components that are NOT in scope for theme prop removal, but their import path must be updated.

### Files in `thorg-presentation/src/styling/` directory
- `vscodeTheme.ts` (to delete)
- `theme.types.ts` (to delete)
- `global.css` (KEEP)
- `flexUtils.module.css` (KEEP)
Directory will NOT be empty after deletions.

### `webview/thorg/hook/` directory
Contains only `useVSCodeTheme.ts`. After deletion, directory can be removed.

### Package.json Dependencies Needed
- `thorg-react-flow/package.json` needs: `"thorg_thorg-react-primitives": "file:../thorg-react-primitives"`
- `thorg-presentation/package.json` needs: `"thorg_thorg-react-primitives": "file:../libs/ui/thorg-react-primitives"`

### Webview Import Resolution (BLOCKER 1 fix)
Webview cannot directly resolve `thorg_thorg-react-primitives` -- it's not in root workspaces, webpack aliases, or tsconfig.
Fix: `thorg-presentation/src/index.ts` re-exports `useApplyThemeVariables` and `PreSetThemes`. Webview imports from `@thorg/presentation` which is already resolved. Zero infrastructure changes.

### WriteVSCodeThemeDevSubCommand Decision
Cannot import `PreSetThemes.Craft` from `thorg-react-primitives` in `src/` layer (Orange vs Purple).
Decision: Delete command (3 files) + clean up registration in `RunDevSubCommand.ts`.

Files to delete:
1. `WriteVSCodeThemeDevSubCommand.ts`
2. `WriteVSCodeThemeDevSubCommandUtils.ts`
3. `WriteVSCodeThemeDevSubCommandUtils.test.ts`

Registration cleanup: `RunDevSubCommand.ts` (import line ~7, usage line ~78).

### Anchor Points to Track
- `@AnchorPoint("anchor_point.a0F7mmdgr9f99D0AcAycp6ux")` in `vscodeTheme.ts` -- file deleted, anchor removed.
- `@AnchorPoint("anchor_point.TkOZxPTdaljypz7vvyy1nQrC")` in `WriteVSCodeThemeDevSubCommand.ts` -- file deleted, anchor removed.
- `@AnchorPoint("anchor_point.cT2cD4zdtZhrwwMtPnpiXKT9.E")` in `ThorgMainWebview.tsx` -- preserve during migration.

### Risk: vscodeTheme.ts type was incomplete
`createVSCodeTheme()` was missing fields that are now required on `ThemeProperties` (same issue as mockThemes). It returned an incomplete `ThemeProperties` object. Deleting it removes this problem.

### Implementation Order for Implementor
1. Phase 2.1: Fix mockThemes -> commit
2. Phase 2.2: Remove useEditorThemeVariables + update DevBootstrapApp + editor-variables.css comment -> commit
3. Phase 2.3: Migrate react-flow components (CSS vars + PreSetThemes.Craft for resolved-value props) -> commit
4. Phase 2.4: Migrate thorg-presentation components + re-export hook/theme from index.ts -> commit (largest change)
5. Phase 2.5: Update webview entry point (import from @thorg/presentation) -> commit
6. Phase 2.6: Delete WriteVSCodeThemeDevSubCommand (3 files) + RunDevSubCommand.ts cleanup -> commit
7. Phase 2.7: Final verification -> no commit needed (just verify)

Each phase should compile successfully before moving to the next. This prevents cascading failures.
