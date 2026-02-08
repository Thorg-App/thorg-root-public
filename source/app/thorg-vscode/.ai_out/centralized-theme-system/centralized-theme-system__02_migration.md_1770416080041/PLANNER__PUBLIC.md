# Phase 02: Migration & Cleanup -- Implementation Plan

## 1. Problem Understanding

**Goal**: Migrate all components from `theme` prop + inline styles to CSS variable consumption (`var(--thorg-*)`), remove old theme code, and wire up `PreSetThemes.Craft` as the active theme via the centralized `useApplyThemeVariables` hook.

**Constraints**:
- This is purely a migration: remove old code, wire new code. Minimal new logic.
- Follow the high-level design decisions exactly.
- Components use `var(--thorg-*)` in style objects or CSS modules -- no new CSS modules needed for most cases.
- `useApplyThemeVariables` sets CSS vars on `:root`, so they are globally available to all components.
- Must fix the pre-existing `compile:test-tools` failure (missing fields in `mockThemes.ts`).
- Some React Flow props (MiniMap `nodeColor`/`maskColor`, Background `color`) require resolved color values, not CSS var strings, because they are used in canvas/SVG rendering that bypasses the CSS cascade.

**Assumptions**:
- Phase 01 is complete: `useApplyThemeVariables` and `PreSetThemes.Craft` exist in `thorg-react-primitives`.
- The `ThemeProperties` interface (in `@thorg/core-data-only`) is stable and will not change.
- `WriteVSCodeThemeDevSubCommand` in `src/vscode/commands/dev/` will be deleted since it imports `createVSCodeTheme` from `@thorg/presentation` (which is being deleted) and the `src/` layer cannot import from React libraries.

## 2. High-Level Architecture

```
BEFORE:
  webview/index.tsx
    -> useVSCodeTheme() -> createVSCodeTheme() [thorg-presentation/styling/vscodeTheme.ts]
    -> passes `theme` prop down to all components
    -> each component uses theme.X.Y in inline styles

  DevBootstrapApp.tsx
    -> useEditorThemeVariables(activeTheme.editor) [thorg-wysiwyg-editor-ts/hooks/]
    -> sets only 47 editor CSS vars

AFTER:
  webview/index.tsx
    -> useApplyThemeVariables(PreSetThemes.Craft) [imported via @thorg/presentation re-export]
    -> sets ALL 126+ CSS vars on :root
    -> components use var(--thorg-*) -- no theme prop needed

  DevBootstrapApp.tsx
    -> useApplyThemeVariables(PreSetThemes.Craft) [thorg-react-primitives/theme/]
    -> sets ALL CSS vars (replaces useEditorThemeVariables)
```

**Libraries affected** (in compilation order):
1. `thorg-ui-test-tools` -- fix missing fields in mockThemes
2. `thorg-react-flow` -- migrate components from theme prop to CSS vars
3. `thorg-presentation` -- remove old theme code, migrate components, add dependency, re-export hook/theme
4. `webview/` -- update entry point, remove useVSCodeTheme
5. `src/` (extension) -- delete WriteVSCodeThemeDevSubCommand and clean up registration

## 3. Compilation Order

The `compile` script runs in this order:
```
asgard-core-shared -> core-data-only -> core-shared -> core -> vscode-shared
  -> test-tools -> react-flow -> presentation -> webview -> webpack
```

This means:
- `test-tools` compiles BEFORE `react-flow` and `presentation` -- fix it first.
- `react-flow` compiles BEFORE `presentation` -- changes to react-flow must compile before presentation can build.
- `presentation` compiles BEFORE `webview`.

## 4. Implementation Phases

### Phase 2.1: Fix `mockThemes.ts` (pre-existing compile failure)

**Goal**: Fix the `compile:test-tools` failure so the full compile chain works.

**Files affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts`

**What changes**:
Both `mockLightTheme` and `mockDarkTheme` are missing required fields that were added to `ThemeProperties`:
- `core.backgrounds` (`BackgroundTiersTheme`: page, surface, elevated, code)
- `core.borders` (`BorderTiersTheme`: muted, default, emphasis)
- `typography.fontFamilies` (`FontFamilyTheme`: prose, heading, mono)
- `typography.headingFontSize` (`HeadingFontSizeTheme`: h1-h6)
- `typography.lineHeights` (`LineHeightTheme`: tight, normal, relaxed)
- `state` (entire `StateColorsTheme` object: errorColor, errorBackground, warningColor, warningBackground, loadingColor)
- `editor.state.warningColor`
- `editor.state.warningBackground`
- `editor.wikiLink` (entire `EditorWikiLinkTheme`: color, hoverColor, backgroundColor, hoverBackgroundColor, brokenColor)
- `editor.blockquote` (entire `EditorBlockquoteTheme`: borderColor, backgroundColor, textColor)
- `editor.code` (entire `EditorCodeTheme`: background, textColor, borderColor)
- `editor.mark` (entire `EditorMarkTheme`: backgroundColor, textColor)

**Key steps**:
1. Add all missing required fields to `mockLightTheme` with appropriate light theme values.
2. Add all missing required fields to `mockDarkTheme` with appropriate dark theme values.
3. Use `satisfies ThemeProperties` (same as `PreSetThemes.Craft`) for compile-time safety.
4. Verify: `npm run compile:test-tools` succeeds.

**Acceptance criteria**:
- `mockLightTheme` and `mockDarkTheme` both satisfy `ThemeProperties` at compile time.
- `npm run compile:test-tools` passes.

---

### Phase 2.2: Remove `useEditorThemeVariables` and update DevBootstrapApp

**Goal**: Delete the old editor-specific theme hook and switch DevBootstrapApp to the centralized hook.

**Files affected**:
- **DELETE**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts`
- **DELETE**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts`
- **MODIFY**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevBootstrapApp.tsx`
- **MODIFY**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editor-variables.css` (add documentation comment)

**What changes in DevBootstrapApp**:
- Remove import of `useEditorThemeVariables` from `../../hooks/useEditorThemeVariables`.
- Add import of `useApplyThemeVariables` and `PreSetThemes` from `thorg_thorg-react-primitives`.
- Replace `useEditorThemeVariables(activeTheme.editor)` with `useApplyThemeVariables(PreSetThemes.Craft)`.
- The dark/light toggle and `mockDarkTheme`/`mockLightTheme` state + the `isDarkTheme` state + the toggle button become dead code since we always use `PreSetThemes.Craft`. Per high-level design: "Editor DevBootstrap uses `PreSetThemes.Craft` via centralized hook" is the approved behavior change. Remove the toggle and simplify.
- Also clean up `DevBootstrapApp.css` if it has styles for the toggle button (`.dev-bootstrap-app__theme-toggle`, `.dev-bootstrap-app__header-row`).

**What changes in `editor-variables.css`**: Add a header comment explaining that these are fallback defaults and that the centralized `useApplyThemeVariables` hook overrides all values at runtime. Keep the file as-is otherwise -- it prevents FOUC on initial render before the useEffect fires.

**Key steps**:
1. Delete `useEditorThemeVariables.ts` and `useEditorThemeVariables.test.ts`.
2. Check if there is a barrel file (`hooks/index.ts`) that re-exports `useEditorThemeVariables`. (Research shows: there is no `hooks/index.ts` barrel file.)
3. Search for any other imports of `useEditorThemeVariables` across the codebase. (Research shows: only `DevBootstrapApp.tsx` and the test file import it.)
4. Update `DevBootstrapApp.tsx`:
   - Replace import from `useEditorThemeVariables` with imports from `thorg_thorg-react-primitives`.
   - Replace `useEditorThemeVariables(activeTheme.editor)` with `useApplyThemeVariables(PreSetThemes.Craft)`.
   - Remove `isDarkTheme` state, `activeTheme` computation, and the theme toggle button.
   - Remove `mockDarkTheme`/`mockLightTheme` imports if no longer used.
   - Clean up related CSS in `DevBootstrapApp.css`.
5. Add header comment to `editor-variables.css`.
6. Verify: The `thorg-wysiwyg-editor-ts` compiles and dev server works.

**Dependency note**: `thorg-wysiwyg-editor-ts` already depends on `thorg_thorg-react-primitives` in its `package.json`. No new dependency needed.

**Acceptance criteria**:
- `useEditorThemeVariables.ts` and test file are deleted.
- `DevBootstrapApp` uses `useApplyThemeVariables(PreSetThemes.Craft)`.
- No imports of `useEditorThemeVariables` exist anywhere in the codebase.
- `editor-variables.css` retains its defaults with updated documentation comment.

---

### Phase 2.3: Migrate `thorg-react-flow` components

**Goal**: Remove `theme` prop from React Flow components and switch to CSS variables where possible, using `PreSetThemes.Craft` resolved values for props that require concrete color strings.

**Files affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-react-flow/src/poc/ReactFlowPoc.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-react-flow/src/components/ReactFlowContainer/ReactFlowContainer.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-react-flow/package.json`

**What changes in `ReactFlowPoc.tsx`**:
- Remove `theme: ThemeProperties` from the `ReactFlowPocProps` interface.
- Remove `theme` from destructured props.
- Replace inline styles that use `theme.X.Y` with `var(--thorg-*)`:
  - `theme.core.backgroundColor` -> `'var(--thorg-core-bg)'`
  - `theme.core.textColor` -> `'var(--thorg-core-text-color)'`
  - `theme.typography.fontFamily` -> `'var(--thorg-typo-font-family)'`
- Remove `theme={theme}` from the `<ReactFlowContainer>` call.

**What changes in `ReactFlowContainer.tsx`**:
- Remove `theme: ThemeProperties` from `ReactFlowContainerProps` interface.
- Remove `theme` from destructured props.
- Import `PreSetThemes` from `thorg_thorg-react-primitives`.
- Update `getNodeStyle()`: remove `theme` parameter, use CSS variable strings:
  - `theme.input.backgroundColor` -> `'var(--thorg-input-bg)'`
  - `theme.input.textColor` -> `'var(--thorg-input-text-color)'`
  - `theme.input.borderColor` -> `'var(--thorg-input-border-color)'` (note: border template literal `` `2px solid ${theme.input.borderColor}` `` becomes `'2px solid var(--thorg-input-border-color)'`)
  - `theme.typography.fontSize.small` -> `'var(--thorg-typo-font-size-small)'`
  - `theme.typography.fontFamily` -> `'var(--thorg-typo-font-family)'`
  - `theme.typography.fontWeight.medium` -> `'var(--thorg-typo-font-weight-medium)'`
- Update `transformGraphDataToElements()`: remove `theme` parameter. `getNodeStyle()` no longer needs `theme`. Use `PreSetThemes.Craft` for `EdgeStyleProvider` (internal, not from parent prop).
- Update `ReactFlow` component: `style={{ background: theme.core.backgroundColor }}` -> `style={{ background: 'var(--thorg-core-bg)' }}`

**IMPORTANT -- Props requiring resolved color values (not CSS var strings)**:

The following React Flow props are used in canvas/SVG rendering that bypasses the CSS cascade. CSS variable strings like `'var(--thorg-minimap-slider-bg)'` will NOT resolve in these contexts. Use `PreSetThemes.Craft` resolved values instead:

- **MiniMap**:
  - `nodeColor={() => PreSetThemes.Craft.minimap.slider.background}` (callback used for canvas rendering)
  - `maskColor={PreSetThemes.Craft.minimap.slider.background}` (SVG mask rendering)
  - `style` prop CAN use CSS vars (DOM element): `style={{ backgroundColor: 'var(--thorg-minimap-bg)', opacity: 'var(--thorg-minimap-fg-opacity)' }}`
- **Background**:
  - `color={PreSetThemes.Craft.core.textColor}` (SVG rendering)
- **EdgeStyleProvider** and **EdgePatterns**: already using `PreSetThemes.Craft` (as established in original plan).

This is consistent: `ReactFlowContainer` already imports `PreSetThemes` for edge styling, so using it for MiniMap and Background requires no additional dependency.

**Key steps**:
1. Add `thorg_thorg-react-primitives` to `thorg-react-flow/package.json` dependencies.
2. Update `ReactFlowPoc.tsx`: remove `theme` prop, use CSS vars for inline styles.
3. Update `ReactFlowContainer.tsx`:
   - Remove `theme` from `ReactFlowContainerProps`.
   - Import `PreSetThemes` from `thorg_thorg-react-primitives`.
   - `getNodeStyle()` -> use CSS var strings, no parameters.
   - `transformGraphDataToElements()` -> use `PreSetThemes.Craft` for `EdgeStyleProvider`.
   - `EdgePatterns` -> pass `PreSetThemes.Craft` as theme prop (internal, not from parent).
   - `ReactFlow` style -> CSS var for background.
   - `MiniMap` -> `PreSetThemes.Craft` for `nodeColor`/`maskColor`, CSS vars for `style`.
   - `Background` -> `PreSetThemes.Craft` for `color`.
4. Remove `theme` from `useMemo` dependency array. Since `PreSetThemes.Craft` is a module-level constant, it does not need to be in the dependency array.
5. Add a code comment noting that `PreSetThemes.Craft` is used directly for props requiring resolved color values (edges, minimap nodeColor/maskColor, background color) until a full CSS-var migration of these APIs is undertaken.
6. Verify: `npm run compile:react-flow` succeeds.

**Acceptance criteria**:
- `ReactFlowPoc` has no `theme` prop.
- `ReactFlowContainer` has no `theme` in its public props interface.
- Node styles use CSS vars.
- Edge styling, MiniMap `nodeColor`/`maskColor`, and Background `color` use `PreSetThemes.Craft` resolved values.
- MiniMap `style` and ReactFlow `style` use CSS vars.
- `npm run compile:react-flow` passes.

---

### Phase 2.4: Add `thorg-react-primitives` dependency to `thorg-presentation`, migrate components, and re-export hook/theme

**Goal**: Migrate `thorg-presentation` components from `theme` prop + inline styles to CSS vars, remove old theme files, and re-export `useApplyThemeVariables` and `PreSetThemes` so downstream consumers (webview) can import them via `@thorg/presentation`.

**Dependency change**:
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/package.json` -- add `"thorg_thorg-react-primitives": "file:../libs/ui/thorg-react-primitives"` to `dependencies`.

**Files to DELETE**:
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/styling/vscodeTheme.ts`
  - **Anchor point note**: `anchor_point.a0F7mmdgr9f99D0AcAycp6ux` is removed with this file deletion. This is a clean removal (entire file deleted).

**Files to evaluate for deletion**:
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/styling/theme.types.ts` -- This is a re-export barrel. Many files in `thorg-presentation` import `ThemeProperties` from this path. Two options:
  - Option A: Delete it and update all importers to import from `@thorg/core-data-only` directly.
  - Option B: Keep it as a convenience re-export.

  **Recommendation**: Option A. This is a migration -- clean up re-exports that add indirection. There are ~14 files importing from it. TypeScript compiler errors will guide the update.

**Note on `styling/` directory**: After deleting `vscodeTheme.ts` and `theme.types.ts`, the `styling/` directory will NOT be empty. It still contains `global.css` and `flexUtils.module.css`. Do not delete the directory.

**Files to MODIFY**:

#### 4a. `ThorgMainWebview.types.ts`
- Remove `theme: ThemeProperties` from `ThorgMainWebviewProps`.
- Remove import of `ThemeProperties` from `../../../styling/theme.types`.

#### 4b. `ThorgMainWebview.tsx`
- Remove `theme` from destructured props.
- Remove `textPanelStyle` inline object that uses `theme.core.*`.
- Replace all `theme.*` references in inline styles with CSS vars:
  - `theme.core.backgroundColor` -> `'var(--thorg-core-bg)'`
  - `theme.core.borderColor` -> `'var(--thorg-core-border-color)'`
  - `theme.core.textColor` -> `'var(--thorg-core-text-color)'`
  - `theme.typography.fontFamily` -> `'var(--thorg-typo-font-family)'`
  - `theme.error.color || theme.core.textColor` -> `'var(--thorg-error-color)'`
- Remove `theme` prop from `<ThorgResizable.Group>`, `<ThorgResizable.Panel>`, `<ThorgResizable.Handle>`.
- Remove `theme` prop from `<ReactFlowPoc>`.
- The `style={{ borderColor: theme.core.borderColor }}` on the inner div -> `style={{ borderColor: 'var(--thorg-core-border-color)' }}`.
- The `panelContent` div's inline `style={textPanelStyle}` -> use CSS vars in the CSS module OR inline style with CSS vars.

**CSS Module approach for panelContent**: The `.panelContent` class in `ThorgMainWebview.module.css` already handles padding/flex. Add the theme colors there:
```css
.panelContent {
  padding: 16px;
  flex: 1;
  box-sizing: border-box;
  overflow: auto;
  background-color: var(--thorg-core-bg);
  border-color: var(--thorg-core-border-color);
  color: var(--thorg-core-text-color);
}
```

#### 4c. `ThorgResizable.types.ts`
- Remove `theme?: ThemeProperties` from `ThorgResizableGroupProps`, `ThorgResizablePanelProps`, `ThorgResizableHandleProps`.
- Remove `ThemeProperties` import from `../../../styling/theme.types`.

#### 4d. `ThorgResizable.tsx`
- Remove `theme` from all component destructured props.
- **Remove the entire `useEffect`** in `ThorgResizableGroup` that sets 4 CSS vars (`--thorg-border-color`, `--thorg-accent-color`, `--thorg-accent-color-active`, `--thorg-text-color`).

  **IMPORTANT**: The CSS module `ThorgResizable.module.css` references these 4 CSS vars:
  - `--thorg-border-color` -> The centralized hook sets `--thorg-core-border-color`. Need to update CSS to use `--thorg-core-border-color`.
  - `--thorg-accent-color` -> Was `theme.core.highlightBackgroundColor`. The centralized hook sets `--thorg-core-highlight-bg`. Update CSS.
  - `--thorg-accent-color-active` -> Was `theme.input.borderColor`. The centralized hook sets `--thorg-input-border-color`. Update CSS.
  - `--thorg-text-color` -> Was `theme.core.textColor`. The centralized hook sets `--thorg-core-text-color`. Update CSS.

  Update `ThorgResizable.module.css`:
  - `var(--thorg-border-color)` -> `var(--thorg-core-border-color)`
  - `var(--thorg-accent-color)` -> `var(--thorg-core-highlight-bg)`
  - `var(--thorg-accent-color-active)` -> `var(--thorg-input-border-color)`
  - `var(--thorg-text-color)` -> `var(--thorg-core-text-color)`

#### 4e. Update `thorg-presentation/src/index.ts`
- Remove: `export * from './styling/vscodeTheme';`
- Remove: `export * from './styling/theme.types';` (since that file is being deleted)
- **Add re-exports for centralized theme hook and preset themes**:
  ```typescript
  export { useApplyThemeVariables } from 'thorg_thorg-react-primitives';
  export { PreSetThemes } from 'thorg_thorg-react-primitives';
  ```
  This allows the webview (which already depends on `@thorg/presentation`) to import `useApplyThemeVariables` and `PreSetThemes` without needing a direct dependency on `thorg_thorg-react-primitives`. This follows the existing pattern where the webview imports from `@thorg/presentation`.

#### 4f. Update all internal importers of `theme.types.ts`
~14 files import `ThemeProperties` from relative paths to `../styling/theme.types`. These need to be updated to import from `@thorg/core-data-only` instead. The affected files include:
- `ThorgResizable.types.ts` (already handled in 4c)
- `ThorgMainWebview.types.ts` (already handled in 4a)
- `QuickQueryView/QuickQueryView.tsx`
- `common/Dropdown/Dropdown.tsx`
- `common/LayoutControl/LayoutControl.tsx`
- `QuickQueryView/QuickQueryTextInput/QuickQueryTextInput.tsx`
- `QuickQueryView/QuickQueryNoteTitle/QuickQueryNoteTitle.tsx`
- `QuickQueryView/QuickQueryResultsList/QuickQueryResultsList.tsx`
- `QuickQueryView/QuickQueryNoteDescription/QuickQueryNoteDescription.tsx`
- `QuickQueryView/QuickQueryNoteName/QuickQueryNoteName.tsx`
- `QuickQueryView/QuickQueryNoteNameWithVault/QuickQueryNoteNameWithVault.tsx`
- `QuickQueryView/QuickQueryResultRow/QuickQueryResultRow.tsx`
- `QuickSearchView/QuickSearchView.tsx`
- `QuickQueryView/QuickQueryNoteVault/QuickQueryNoteVault.tsx`

**Note**: These QuickQuery/QuickSearch components still use `theme` prop for their own purposes. This phase only targets the components listed in the task scope. Do NOT remove `theme` from QuickQuery components -- they are out of scope.

For these out-of-scope files: just change the import path from relative `../styling/theme.types` to `@thorg/core-data-only` (or from `'../../styling/theme.types'` etc.). This is a mechanical find-and-replace.

#### 4g. Delete `theme.types.ts`
After updating all importers, delete `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/styling/theme.types.ts`.

**Key steps** (ordered):
1. Add `thorg_thorg-react-primitives` dependency to `thorg-presentation/package.json`.
2. Update all ~14 files that import from `../styling/theme.types` to import from `@thorg/core-data-only`.
3. Delete `vscodeTheme.ts` (anchor point `anchor_point.a0F7mmdgr9f99D0AcAycp6ux` removed with it).
4. Delete `theme.types.ts`.
5. Update `thorg-presentation/src/index.ts`:
   - Remove the two `export` lines for deleted files.
   - Add re-exports for `useApplyThemeVariables` and `PreSetThemes` from `thorg_thorg-react-primitives`.
6. Migrate `ThorgResizable.types.ts`: remove `theme` from all interfaces.
7. Migrate `ThorgResizable.tsx`: remove `theme` from props, remove `useEffect`, remove `useEffect` import if no longer needed.
8. Migrate `ThorgResizable.module.css`: update CSS var names.
9. Migrate `ThorgMainWebview.types.ts`: remove `theme` from props.
10. Migrate `ThorgMainWebview.tsx`: remove `theme`, use CSS vars.
11. Update `ThorgMainWebview.module.css`: add theme-related CSS properties to `.panelContent`.
12. Run `npm install` (needed after `package.json` change).
13. Verify: `npm run compile:presentation` succeeds.

**Acceptance criteria**:
- `vscodeTheme.ts` and `theme.types.ts` are deleted.
- `ThorgMainWebview` uses CSS vars, no `theme` prop.
- `ThorgResizable` components have no `theme` prop, no ad-hoc CSS var injection.
- `ThorgResizable.module.css` uses `--thorg-core-*` and `--thorg-input-*` variable names.
- All imports updated from relative `theme.types` to `@thorg/core-data-only`.
- `thorg-presentation/src/index.ts` re-exports `useApplyThemeVariables` and `PreSetThemes`.
- `npm run compile:presentation` passes.

---

### Phase 2.5: Update webview entry point

**Goal**: Wire up the centralized hook in the webview entry point and delete old theme hook.

**Files affected**:
- **DELETE**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/webview/thorg/hook/useVSCodeTheme.ts`
- **MODIFY**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/webview/thorg/index.tsx`

**What changes in `index.tsx`**:
- Remove import of `useVSCodeTheme` from `./hook/useVSCodeTheme`.
- Add import of `useApplyThemeVariables` and `PreSetThemes` **from `@thorg/presentation`** (NOT from `thorg_thorg-react-primitives`). This works because Phase 2.4 added re-exports in `thorg-presentation/src/index.ts`. The webview already has `@thorg/presentation` as a resolved dependency via webpack aliases and tsconfig paths. Zero infrastructure changes needed.
- Remove `const theme = useVSCodeTheme();`.
- Add `useApplyThemeVariables(PreSetThemes.Craft);`.
- Remove inline styles from the wrapping `<div>` that use `theme.typography.fontFamily` and `theme.core.textColor`. Replace with CSS vars:
  ```tsx
  <div style={{
    fontFamily: 'var(--thorg-typo-font-family)',
    color: 'var(--thorg-core-text-color)',
    height: '100%',
    display: 'flex',
    flexDirection: 'column',
  }}>
  ```
- Remove `theme={theme}` from `<ThorgMainWebview>`.

**Key steps**:
1. Delete `useVSCodeTheme.ts`.
2. Check if `webview/thorg/hook/` directory has other files. If not, delete the directory.
3. Update `index.tsx`: import from `@thorg/presentation`, wire hook, remove theme prop passing.
4. Verify: `npm run compile:webview` succeeds.

**Acceptance criteria**:
- `useVSCodeTheme.ts` is deleted.
- `index.tsx` uses `useApplyThemeVariables(PreSetThemes.Craft)` imported from `@thorg/presentation`.
- No `theme` prop passed to `ThorgMainWebview`.
- `npm run compile:webview` passes.

---

### Phase 2.6: Delete `WriteVSCodeThemeDevSubCommand` and clean up registration

**Goal**: Remove the dev command that uses `createVSCodeTheme` since that function is being deleted, and the `src/` layer (Orange/NodeJS) cannot import from React libraries where `PreSetThemes` lives.

**Files to DELETE (3 files)**:
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts`
  - **Anchor point note**: `anchor_point.TkOZxPTdaljypz7vvyy1nQrC` is removed with this file deletion.
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.test.ts`

**File to MODIFY (registration cleanup)**:
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/src/vscode/commands/dev/RunDevSubCommand.ts`
  - Remove the import of `WriteVSCodeThemeDevSubCommand` (line ~7).
  - Remove the registration/usage of `WriteVSCodeThemeDevSubCommand` (line ~78).

**Key steps**:
1. Read `RunDevSubCommand.ts` to understand the registration pattern (import and array/map entry).
2. Remove the import of `WriteVSCodeThemeDevSubCommand` from `RunDevSubCommand.ts`.
3. Remove the entry that registers `WriteVSCodeThemeDevSubCommand` in `RunDevSubCommand.ts`.
4. Delete all 3 WriteVSCodeTheme files.
5. Verify: `npm run compile` succeeds (specifically the `src/` layer).

**Acceptance criteria**:
- All 3 WriteVSCodeTheme files are deleted.
- `RunDevSubCommand.ts` no longer imports or references `WriteVSCodeThemeDevSubCommand`.
- No imports of `createVSCodeTheme` exist in the codebase.
- Extension compiles successfully.

---

### Phase 2.7: Final verification and cleanup

**Goal**: Ensure everything compiles, tests pass, and no orphaned imports remain.

**Key steps**:
1. Run `npm install` from root (if any `package.json` changes not yet installed).
2. Run `./compile.sh` -- should succeed end to end.
3. Run `npm run test` -- all tests should pass.
4. Search for any remaining imports of deleted modules:
   - `useEditorThemeVariables`
   - `useVSCodeTheme`
   - `createVSCodeTheme`
   - `vscodeTheme` (from presentation)
   - `theme.types` (from presentation styling)
   - `WriteVSCodeThemeDevSubCommand`
5. Search for any remaining `theme: ThemeProperties` in migrated components' props interfaces.
6. Verify the `webview/thorg/hook/` directory is cleaned up (deleted if empty).
7. Note: `thorg-presentation/src/styling/` directory still contains `global.css` and `flexUtils.module.css` -- do NOT delete it.
8. If a Storybook build exists, verify it still works: `npm run build-storybook`.

**Acceptance criteria**:
- `./compile.sh` succeeds.
- `npm run test` passes.
- No orphaned imports of deleted modules.
- No `theme: ThemeProperties` on migrated component interfaces.

## 5. Testing Strategy

### Automated Tests
- **Phase 2.1**: `npm run compile:test-tools` verifies mockThemes fix.
- **Phase 2.2**: Existing `thorg-wysiwyg-editor-ts` tests must still pass after removing `useEditorThemeVariables`. The test file for the deleted hook is also deleted, so no broken test references.
- **Phase 2.3**: Any existing `thorg-react-flow` tests that use `theme` prop must be updated.
- **Phase 2.4**: Any tests for `ThorgMainWebview`, `ThorgResizable`, or other migrated components that pass `theme` prop must be updated.
- **Phase 2.7**: Full `npm run test` across the project.

### Manual Verification
- **Craft theme visual check**: After all phases, run the extension (`./run.sh`) and verify the webview renders with correct Craft theme colors (dark background `#1a1b1e`, serif fonts, blue accents).
- **Editor DevBootstrap**: Run the WYSIWYG editor dev server and verify it renders with Craft theme.
- **Resizable panels**: Verify resize handles still show correct hover/active colors.
- **React Flow graph**: Verify node colors, edge patterns, minimap, and background dots render correctly.

### Key Test Scenarios
1. Components render correctly without `theme` prop.
2. CSS variables are applied to `:root` and cascade to all components.
3. ThorgResizable handle hover/active states use correct colors from CSS vars.
4. React Flow nodes display with correct input theme styling.
5. Minimap shows correct background/slider colors (using resolved values from `PreSetThemes.Craft`).
6. Background dots render with correct color (using resolved value from `PreSetThemes.Craft`).

## 6. Risk Areas

### Risk 1: `ThorgResizable.module.css` variable name changes
The CSS module uses custom var names (`--thorg-border-color`, `--thorg-accent-color`, etc.) that are NOT the same as the centralized hook's variable names. This is the highest-risk change because a mismatch will cause invisible/wrong styling.

**Mitigation**: Carefully map old var names to new var names. Verify visually.

### Risk 2: React Flow props requiring resolved color values
`MiniMap.nodeColor`, `MiniMap.maskColor`, `Background.color`, and edge styling all require resolved color strings (not CSS var references) because they bypass the CSS cascade in canvas/SVG rendering. Using CSS var strings here would produce invisible/transparent rendering.

**Mitigation**: Use `PreSetThemes.Craft` resolved values consistently for all such props. Add code comment explaining why. This is the same approach used for `EdgeStyleProvider`.

### Risk 3: QuickQuery/QuickSearch components still use `theme` prop
These are out of scope but import from `theme.types.ts` which is being deleted. The import path change is mechanical but touches many files.

**Mitigation**: This is a safe find-and-replace operation. Use TypeScript compiler errors as a guide.

### Risk 4: `WriteVSCodeThemeDevSubCommand` deletion completeness
Three files must be deleted (command, utils, utils test) plus registration cleanup in `RunDevSubCommand.ts`.

**Mitigation**: All files and the registration file are explicitly listed in Phase 2.6.

## 7. Open Questions / Decisions Needed

1. **DevBootstrapApp dark/light toggle**: The plan removes the toggle (since we always use `PreSetThemes.Craft`). If the engineer wants to keep a theme toggle for dev purposes, we could wire it to `useApplyThemeVariables(isDark ? mockDarkTheme : mockLightTheme)` instead. This is a minor change either way.

2. **`editor-variables.css` retention**: The plan recommends keeping it as fallback defaults. If the engineer prefers to remove it for cleanliness, that is also fine -- the centralized hook covers all variables.

## 8. Summary of File Operations

### Files to DELETE (8 files)
| File | Reason |
|------|--------|
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.ts` | Replaced by centralized hook |
| `libs/ui/thorg-wysiwyg-editor-ts/src/hooks/useEditorThemeVariables.test.ts` | Tests for deleted hook |
| `thorg-presentation/src/styling/vscodeTheme.ts` | Clean break from VSCode theme mapping. Anchor point `anchor_point.a0F7mmdgr9f99D0AcAycp6ux` removed. |
| `thorg-presentation/src/styling/theme.types.ts` | Re-export barrel; importers updated to use `@thorg/core-data-only` |
| `webview/thorg/hook/useVSCodeTheme.ts` | Replaced by centralized hook |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommand.ts` | Uses deleted `createVSCodeTheme`. Anchor point `anchor_point.TkOZxPTdaljypz7vvyy1nQrC` removed. |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.ts` | Utils for deleted command |
| `src/vscode/commands/dev/sub/commands/WriteVSCodeThemeDevSubCommandUtils.test.ts` | Tests for deleted utils |

### Files to MODIFY (20+ files)
| File | Change |
|------|--------|
| `libs/ui/thorg-ui-test-tools/src/theme/mockThemes.ts` | Add missing required fields |
| `libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevBootstrapApp.tsx` | Use centralized hook, remove toggle |
| `libs/ui/thorg-wysiwyg-editor-ts/src/internal/styling/editor-variables.css` | Add documentation comment |
| `libs/ui/thorg-react-flow/package.json` | Add `thorg-react-primitives` dependency |
| `libs/ui/thorg-react-flow/src/poc/ReactFlowPoc.tsx` | Remove `theme` prop, use CSS vars |
| `libs/ui/thorg-react-flow/src/components/ReactFlowContainer/ReactFlowContainer.tsx` | Remove `theme` prop, use CSS vars + `PreSetThemes.Craft` for edges/minimap/background |
| `thorg-presentation/package.json` | Add `thorg-react-primitives` dependency |
| `thorg-presentation/src/index.ts` | Remove deleted re-exports, add re-exports for `useApplyThemeVariables` and `PreSetThemes` |
| `thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx` | Remove `theme`, use CSS vars |
| `thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.types.ts` | Remove `theme` from props |
| `thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.module.css` | Add theme CSS properties |
| `thorg-presentation/src/components/common/resizable/ThorgResizable.tsx` | Remove `theme`, remove `useEffect` |
| `thorg-presentation/src/components/common/resizable/ThorgResizable.types.ts` | Remove `theme` from interfaces |
| `thorg-presentation/src/components/common/resizable/ThorgResizable.module.css` | Update CSS var names |
| `webview/thorg/index.tsx` | Use centralized hook from `@thorg/presentation`, remove `theme` prop passing |
| `src/vscode/commands/dev/RunDevSubCommand.ts` | Remove import and registration of `WriteVSCodeThemeDevSubCommand` |
| ~14 files in `thorg-presentation/src/components/` | Update import path from `theme.types` to `@thorg/core-data-only` |

### Dependency changes
| Package | Change |
|---------|--------|
| `thorg-react-flow/package.json` | Add `"thorg_thorg-react-primitives": "file:../thorg-react-primitives"` |
| `thorg-presentation/package.json` | Add `"thorg_thorg-react-primitives": "file:../libs/ui/thorg-react-primitives"` |
