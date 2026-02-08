# PLAN_REVIEWER Private Notes -- Phase 02: ResolvedVSCodeTheme Implementation

## Review Session: 2026-02-06

### Codebase Verification Summary

1. **ValType.ts** -- Verified. Class-based pattern with static fields. Plan correctly identifies the pattern.
   - `UserSpecificity.USER_NON_IDENTIFYING` is a reasonable choice for theme data.
   - The class has ~70+ existing static fields; adding one more is trivial.

2. **webview/thorg/index.tsx** -- Verified structure.
   - `webviewOutFactory` is created at module level (lines 58-62).
   - `root.render()` happens at line 67.
   - Plan says to insert between them -- this is correct.
   - Import path is `@thorg/presentation` (NOT `@thorg/core-shared` for presentation types).

3. **thorg-presentation/src/index.ts** -- Verified barrel pattern.
   - Uses `export * from './path'` consistently.
   - Plan's barrel export approach matches.

4. **thorg-presentation/src/styling/** -- Verified directory structure.
   - Currently flat: `theme.types.ts`, `vscodeTheme.ts`, CSS files.
   - Creating a subdirectory `resolvedVSCodeTheme/` is a clean approach.

5. **Test patterns** -- Verified from `useHeartbeat.test.ts`.
   - GIVEN/WHEN/THEN naming convention is used.
   - vitest + jsdom environment confirmed in `vitest.unittest.config.mts`.

6. **tsconfig** -- DOM lib confirmed in `thorg-presentation/tsconfig.json`.

7. **CSS variable naming** -- Verified from `createVSCodeTheme()`:
   - `--vscode-editor-background` (hyphenated)
   - `--vscode-foreground` (base, no category prefix)
   - `--vscode-editorCursor-foreground` (camelCase merged)
   - `--vscode-inputValidation-errorBorder` (camelCase merged)
   - `--vscode-input-background` (hyphenated category)
   - Pattern is complex but plan documents it well.

### Issues Found

#### MINOR: Import path inconsistency in Phase G
Plan says: `Import VSCodeThemeResolver from @thorg/presentation`
And: `Import Val, ValType from @thorg/core-shared`
Both are correct. But Phase F verification says "Consumers can import ... from `@thorg/presentation`" -- that is correct too.

#### MINOR: Plan mentions `@thorg/core-shared` for Val/ValType in webview
This is correct -- webview/thorg/index.tsx already imports from `@thorg/core-shared`.
But the vitest alias maps `@thorg/core-shared` to thorg-core-shared-ts. ValType lives in asgard-core-shared-ts.
Need to verify the re-export chain. Checked -- thorg-core-shared-ts re-exports from asgard-core-shared-ts. This is fine.

#### OBSERVATION: No type safety between map and interface
The plan uses `Record<string, string>` for the map. There is no compile-time guarantee that the map keys match the interface structure. This is a known trade-off -- flagged as minor since tests cover it.

#### OBSERVATION: The `setNestedProperty` helper uses dynamic property assignment
This means the returned object is typed via assertion (`as ResolvedVSCodeTheme`), not via structural construction. This is a pragmatic trade-off for DRY -- the alternative would be 290+ lines of explicit property assignment that duplicates the map.

### Assessment
Plan is solid. Well-structured, aligns with high-level design, follows project conventions. No blockers.
Only minor adjustments needed around export names and one small concern about the variable map not being exported from the barrel (should it be? Probably yes for future consumers).
