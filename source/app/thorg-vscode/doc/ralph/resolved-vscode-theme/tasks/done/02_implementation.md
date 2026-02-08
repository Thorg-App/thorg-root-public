# Phase 02: Implementation

## Objective

Implement `ResolvedVSCodeTheme` interfaces, `VSCodeThemeResolver`, tests, barrel exports, and webview startup integration with JSON logging.

## Prerequisites

- Phase 01 (Research Variable Rarity) complete
- Rarity report available at `doc/ralph/resolved-vscode-theme/research/variable-rarity-report.md`
- Review rarity report: if any new commonly-set variables were discovered, add them to the interfaces

## Scope

### In Scope

- `ResolvedVSCodeTheme` and all sub-interfaces (as defined in high-level spec)
- `VSCodeThemeResolver` class with static `resolveVSCodeTheme()` method
- CSS variable name mapping (constant map from interface property paths to CSS variable names)
- Unit tests for the resolver
- Barrel exports from `thorg-presentation`
- Webview integration: call resolver at startup, log JSON to `Out`
- Add `ValType` for resolved theme data (e.g., `ValType.RESOLVED_VSCODE_THEME`)

### Out of Scope

- Mapping `ResolvedVSCodeTheme` -> `ThemeProperties`
- Fallback chain logic
- Re-resolution on theme change
- Modifying `createVSCodeTheme()` or `useVSCodeTheme()`
- Expanding `ThemeProperties` interface

## Implementation Guidance

### File Structure

```
thorg-presentation/src/styling/resolvedVSCodeTheme/
├── ResolvedVSCodeTheme.ts          # All interfaces
├── VSCodeThemeResolver.ts           # Resolver class
├── VSCodeThemeResolver.test.ts      # Tests
├── vscodeVariableMap.ts             # CSS variable name -> property path mapping
└── index.ts                         # Barrel export
```

### Interface Implementation

All interfaces are defined in the high-level spec. Key rules:
- All properties `readonly` and optional (`string | undefined`)
- Group by VSCode CSS variable prefix categories
- ~33 root-level groups, sub-objects for deeper nesting
- TSDoc on each sub-interface: brief description + link to VSCode theme color docs section

### CSS Variable Mapping

Create a constant map that maps each interface property path to its CSS variable name. This is the single source of truth for the resolver.

```typescript
// Example structure (not exhaustive):
const VSCODE_CSS_VARIABLE_MAP = {
  'base.foreground': '--vscode-foreground',
  'base.errorForeground': '--vscode-errorForeground',
  'editor.background': '--vscode-editor-background',
  'editor.cursor.foreground': '--vscode-editorCursor-foreground',
  'editor.bracketHighlight.foreground1': '--vscode-editorBracketHighlight-foreground1',
  'terminal.ansiRed': '--vscode-terminal-ansiRed',
  'font.family': '--vscode-font-family',
  // ... all ~290 entries
} as const;
```

Note the CSS variable naming convention:
- `editor.background` -> `--vscode-editor-background` (dot to hyphen)
- `editorCursor.foreground` -> `--vscode-editorCursor-foreground` (camelCase prefix preserved)
- `inputValidation.errorBorder` -> `--vscode-inputValidation-errorBorder`
- Font variables are special: `--vscode-font-family`, `--vscode-editor-font-family`

### Resolver Implementation

```typescript
class VSCodeThemeResolver {
  /**
   * Resolves all VSCode CSS variables from the webview DOM.
   * Must be called in a webview context where document is available.
   */
  static resolveVSCodeTheme(doc: Document = document): ResolvedVSCodeTheme {
    // 1. Get computed style from document element
    // 2. Iterate over VSCODE_CSS_VARIABLE_MAP
    // 3. Read each variable via getComputedStyle(doc.documentElement).getPropertyValue(varName)
    // 4. Map empty string to undefined
    // 5. Build and return the nested ResolvedVSCodeTheme object
  }
}
```

Accept `Document` parameter (defaulting to global `document`) for testability.

### Testing

Use vitest with jsdom. Mock `getComputedStyle` to return controlled values.

Test cases:
- GIVEN a document with CSS variables set WHEN resolveVSCodeTheme is called THEN returns populated ResolvedVSCodeTheme
- GIVEN a document with no CSS variables WHEN resolveVSCodeTheme is called THEN all properties are undefined
- GIVEN a document with partial CSS variables WHEN resolveVSCodeTheme is called THEN only set properties are populated
- GIVEN a CSS variable returns empty string WHEN resolveVSCodeTheme is called THEN that property is undefined

### Webview Integration

In `webview/thorg/index.tsx` (or near `useVSCodeTheme` hook usage in App component):

1. Call `VSCodeThemeResolver.resolveVSCodeTheme()` before or during React mount
2. Log the result to `Out` as JSON:
   ```typescript
   const resolvedTheme = VSCodeThemeResolver.resolveVSCodeTheme();
   out.infoNoWaiting('Resolved VSCode theme', new Val(resolvedTheme, ValType.RESOLVED_VSCODE_THEME));
   ```
3. Create a new `ValType.RESOLVED_VSCODE_THEME` in the ValType definitions

### Barrel Exports

Update `thorg-presentation/src/index.ts` to export:
- `ResolvedVSCodeTheme` and all sub-interfaces
- `VSCodeThemeResolver`

### Rarity Annotations

After reviewing the Phase 01 rarity report:
- Add TSDoc annotations to interface properties indicating rarity tier (A/B/C/D)
- Example: `/** Tier A - set by 90%+ themes */ background?: string;`
- This helps future developers understand which properties are reliably available

## Acceptance Criteria

- [ ] All `ResolvedVSCodeTheme` interfaces implemented matching high-level spec
- [ ] `VSCodeThemeResolver.resolveVSCodeTheme()` reads all ~290 CSS variables
- [ ] Empty CSS values (`""`) mapped to `undefined`
- [ ] `Document` parameter for testability (defaults to global `document`)
- [ ] CSS variable mapping constant covers all ~290 variables
- [ ] Unit tests cover: full resolution, no variables set, partial variables, empty string handling
- [ ] `ValType.RESOLVED_VSCODE_THEME` created
- [ ] Resolved theme logged to `Out` as JSON at webview startup
- [ ] Barrel exports updated in `thorg-presentation/src/index.ts`
- [ ] Rarity tier annotations on interface properties (from Phase 01 research)
- [ ] `./compile.sh` passes
- [ ] All existing tests pass (`npm run test`)

## Notes

- The `thorg-presentation` tsconfig already includes `DOM` lib, so `document` and `getComputedStyle` are available.
- The webview `OutFactory` is created in `webview/thorg/index.tsx` — use `webviewOutFactory.getOutForClass('VSCodeThemeResolver')`.
- The `useVSCodeTheme` hook is in `webview/thorg/hook/useVSCodeTheme.ts` — do NOT modify it in this phase.
- Reference file for Dracula's full color keys: `.tmp/dracula_all_color_keys_raw.txt`
