# PLANNER PRIVATE -- Phase 02: ResolvedVSCodeTheme Implementation

## Research Findings

### Existing Patterns Observed
- `createVSCodeTheme()` in `thorg-presentation/src/styling/vscodeTheme.ts` returns `ThemeProperties` with CSS variable strings
- `ValType` is a class in `asgard-core-shared-ts` with static fields, re-exported by `thorg-core-shared-ts`
- `Val` takes `(value: any, valType: ValType, description?: string, name?: string)`
- `Out.infoNoWaiting(message, ...values: Val[])` for logging
- Webview uses `webviewOutFactory.getOutForClass(className)` pattern
- Barrel exports: `export * from './path'` in `thorg-presentation/src/index.ts`
- Tests: vitest + jsdom, GIVEN/WHEN/THEN, mocked Out

### Key Design Decisions Made During Planning

1. **ValType location**: Goes in `asgard-core-shared-ts/src/logging/data/ValType.ts` since thorg-core-shared-ts just re-exports from asgard.
   - UserSpecificity: `USER_NON_IDENTIFYING` -- the resolved theme contains color values that are determined by which VSCode theme the user chose, but these are non-identifying metadata (not PII).

2. **Phase 01 gap additions**:
   - MUST add `editorLineNumber.activeForeground` (Tier A, 9/10 themes) -- goes in `editor.lineNumber.activeForeground`
   - SHOULD add `editorInlayHint.foreground/background` (Tier B, 5-6/10) -- new sub-object `editor.inlayHint`
   - SHOULD add `tree.indentGuidesStroke` (Tier B, 5/10) -- needs new category or fits base? Best as new `tree` sub-interface or add to base
   - LOW priority gaps (Tier C) -- skip for now, can add in future

3. **CSS variable map design**: Use a flat record `Record<string, string>` mapping dot-path to CSS variable name. The resolver iterates this map and builds the nested object dynamically.

4. **Empty string handling**: `getComputedStyle().getPropertyValue()` returns `""` for unset variables. Map to `undefined`.

5. **Document parameter**: Accept `Document` parameter defaulting to global `document` for testability.

6. **No runtime DOM dependency in interfaces**: Interfaces are pure data types. Only `VSCodeThemeResolver` depends on DOM.

### CSS Variable Naming Convention Analysis
From the existing `createVSCodeTheme()` usage:
- `--vscode-editor-background` = `editor.background`
- `--vscode-editorCursor-foreground` = `editorCursor.foreground` -> maps to `editor.cursor.foreground` in our interface
- `--vscode-inputValidation-errorBorder` = `inputValidation.errorBorder` -> maps to `input.validation.errorBorder`
- `--vscode-font-family` = font.family
- `--vscode-foreground` = base.foreground (no prefix for base category)
- `--vscode-selection-background` = base.selectionBackground (special: uses hyphen)

### Resolver Build Strategy
The resolver needs to:
1. Read all CSS vars from getComputedStyle
2. Build a nested object from dot-path keys
This suggests two approaches:
- **A**: Iterate the flat map, set properties on nested objects using path splitting
- **B**: Build each sub-object explicitly using helper functions

Approach B is more explicit and type-safe. Each sub-object builder is a small function that reads specific CSS vars. But this duplicates the mapping knowledge.

Approach A with a flat map is DRY -- single source of truth. The map is the authoritative mapping. The resolver reads from it.

**Decision**: Use a flat map + a generic nested-object builder. The flat map is the single source of truth. The builder parses dot-paths to create the nested structure. This is DRY and maintainable. For type safety, the result is cast as `ResolvedVSCodeTheme`.

### Potential Concerns
- The nested object builder needs to handle 3 levels of nesting (e.g., `editor.bracketHighlight.foreground1`)
- Performance: ~290 getPropertyValue calls at startup -- negligible

### Test Environment
- vitest + jsdom for thorg-presentation tests
- jsdom supports `getComputedStyle` but returns empty strings by default
- Tests should mock `getComputedStyle` to return controlled values
- vitest config at: `thorg-presentation/vitest.unittest.config.mts` (jsdom environment)
- Also covered by `vitest.intellij.test.config.mts` (node environment) -- but this one is node, not jsdom
- For the resolver test: needs DOM, so use the unittest config which has jsdom

### Font variables -- special case
- `--vscode-font-family` -> `font.family`
- `--vscode-editor-font-family` -> `font.editorFontFamily`
- `--vscode-editor-font-size` -> `font.editorFontSize`
- `--vscode-editor-font-weight` -> `font.editorFontWeight`
These don't follow the standard camelCase-hyphen pattern. They use hyphen-separated words.

### Where to integrate in webview
- `webview/thorg/index.tsx` -- call before `root.render()` for synchronous resolution
- Use `webviewOutFactory.getOutForClass('VSCodeThemeResolver')` to get Out instance
