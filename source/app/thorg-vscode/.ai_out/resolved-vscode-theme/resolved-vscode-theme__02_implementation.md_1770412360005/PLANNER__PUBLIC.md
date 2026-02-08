# Phase 02: ResolvedVSCodeTheme -- Implementation Plan

## 1. Problem Understanding

### Goal
Create a typed data structure (`ResolvedVSCodeTheme`) that captures ~290 resolved VSCode CSS variable values at webview startup, along with a `VSCodeThemeResolver` class that reads actual computed color values from the DOM via `getComputedStyle`. Log the resolved theme as JSON to `Out` for developer validation. This is infrastructure-only -- no user-facing behavior changes.

### Constraints
- All interface properties are `readonly` and optional (`string | undefined`)
- `VSCodeThemeResolver.resolveVSCodeTheme()` accepts a `Document` parameter for testability (defaults to global `document`)
- Empty CSS variable values (`""` from `getComputedStyle`) are mapped to `undefined`
- Must NOT modify existing `createVSCodeTheme()`, `useVSCodeTheme`, or `ThemeProperties`
- Must add gap variables discovered in Phase 01 rarity research (especially Tier A/B gaps)
- Lives in `thorg-presentation` (Purple layer -- React-dependent, NodeJS-free, has DOM lib in tsconfig)

### Assumptions
- The webview DOM has VSCode CSS variables injected before our code runs (this is guaranteed by VSCode's webview lifecycle)
- `getComputedStyle(document.documentElement).getPropertyValue(varName)` reliably returns the resolved value or `""` for unset variables
- ~290 `getPropertyValue` calls at startup is negligible for performance

---

## 2. High-Level Architecture

```
Files to create/modify:

thorg-presentation/src/styling/resolvedVSCodeTheme/
  ResolvedVSCodeTheme.ts          -- All interfaces (~33 sub-interfaces + root)
  vscodeVariableMap.ts             -- Flat map: dot-path -> CSS variable name (single source of truth)
  VSCodeThemeResolver.ts           -- Static resolveVSCodeTheme() method
  VSCodeThemeResolver.test.ts      -- Unit tests
  index.ts                         -- Barrel export for the directory

thorg-presentation/src/index.ts    -- Add barrel re-export
asgard-core-shared-ts/.../ValType.ts  -- Add RESOLVED_VSCODE_THEME
webview/thorg/index.tsx            -- Integration: call resolver + log
```

### Data Flow at Webview Startup

```
[VSCode injects CSS vars into webview DOM]
        |
        v
[webview/thorg/index.tsx]
        |  calls VSCodeThemeResolver.resolveVSCodeTheme(document)
        v
[VSCodeThemeResolver]
        |  reads VSCODE_CSS_VARIABLE_MAP
        |  calls getComputedStyle(doc.documentElement).getPropertyValue(cssVar) for each entry
        |  maps "" -> undefined
        |  builds nested ResolvedVSCodeTheme object
        v
[ResolvedVSCodeTheme]  -->  logged as JSON via Out.infoNoWaiting(...)
```

---

## 3. Implementation Phases

### Phase A: Interfaces (ResolvedVSCodeTheme.ts)

**Goal**: Define all typed interfaces for the resolved theme data.

**File**: `thorg-presentation/src/styling/resolvedVSCodeTheme/ResolvedVSCodeTheme.ts`

**Key Steps**:
1. Create the root `ResolvedVSCodeTheme` interface with ~33 optional readonly category properties
2. Create each sub-interface (e.g., `ResolvedVSCodeBase`, `ResolvedVSCodeEditor`, `ResolvedVSCodeTerminal`, etc.)
3. All leaf properties are `readonly propertyName?: string`
4. Nested sub-objects within sub-interfaces use inline readonly interfaces (e.g., `editor.cursor`, `editor.bracketHighlight`, etc.)
5. Add TSDoc on each sub-interface with a brief description and rarity tier annotations on properties

**Additions from Phase 01 Gaps** (HIGH and MEDIUM priority):
- Add `activeForeground?: string` to `editor.lineNumber` sub-object (Tier A, 9/10 themes -- this is the most critical gap)
- Add `inlayHint?: { readonly foreground?: string; readonly background?: string }` to the `editor` sub-interface (Tier B, 5-6/10 themes)
- Add new `tree` category to the root interface: `readonly tree?: ResolvedVSCodeTree` with `indentGuidesStroke?: string` (Tier B, 5/10 themes)

**Design Decision -- Rarity Annotations**:
- Use concise TSDoc on properties: `/** Tier A (9/10) */` or `/** Tier D (0/10) */`
- Only annotate where the tier is not obvious from context (most sub-interface properties can have a header comment for the typical tier of that category)

**Dependencies**: None (pure type definitions)

**Verification**: `./compile.sh` passes (types are syntactically correct)

---

### Phase B: CSS Variable Map (vscodeVariableMap.ts)

**Goal**: Create the single source of truth mapping between interface property paths and CSS variable names.

**File**: `thorg-presentation/src/styling/resolvedVSCodeTheme/vscodeVariableMap.ts`

**Key Steps**:
1. Define `VSCODE_CSS_VARIABLE_MAP` as a `Record<string, string>` constant (or `as const` object)
2. Each key is a dot-path matching the interface structure (e.g., `'editor.background'`, `'editor.cursor.foreground'`, `'base.foreground'`)
3. Each value is the CSS variable name (e.g., `'--vscode-editor-background'`, `'--vscode-editorCursor-foreground'`, `'--vscode-foreground'`)
4. Include ALL ~290+ variables (including the Phase 01 gap additions)

**CSS Variable Naming Convention** (must be followed precisely):

| Interface Path | CSS Variable | Rule |
|---|---|---|
| `base.foreground` | `--vscode-foreground` | Base category: no prefix between `--vscode-` and property |
| `base.selectionBackground` | `--vscode-selection-background` | Special: `selection.background` uses hyphen |
| `base.widgetShadow` | `--vscode-widget-shadow` | Special: `widget.shadow` uses hyphen |
| `editor.background` | `--vscode-editor-background` | Standard: category-property with hyphen |
| `editor.cursor.foreground` | `--vscode-editorCursor-foreground` | Sub-component: camelCase merged prefix |
| `editor.bracketHighlight.foreground1` | `--vscode-editorBracketHighlight-foreground1` | Deep nesting: camelCase prefix |
| `input.validation.errorBackground` | `--vscode-inputValidation-errorBackground` | camelCase merged: `inputValidation` |
| `font.family` | `--vscode-font-family` | Special font variables |
| `font.editorFontFamily` | `--vscode-editor-font-family` | Special font variables |
| `statusBar.item.activeBackground` | `--vscode-statusBarItem-activeBackground` | camelCase merged: `statusBarItem` |
| `activityBar.badge.background` | `--vscode-activityBarBadge-background` | camelCase merged: `activityBarBadge` |
| `notification.background` | `--vscode-notifications-background` | Note: CSS var uses plural `notifications` |
| `tree.indentGuidesStroke` | `--vscode-tree-indentGuidesStroke` | New gap addition |

**CRITICAL**: The CSS variable names MUST exactly match what VSCode injects. The implementor should cross-reference with the existing `createVSCodeTheme()` in `vscodeTheme.ts` for known-correct variable names, and with VSCode's official theme color reference for the rest.

**Dependencies**: None (pure constant)

**Verification**: Compare entry count against the interface property count. The map and interfaces should have the same number of leaf properties.

---

### Phase C: Resolver (VSCodeThemeResolver.ts)

**Goal**: Implement the class that reads CSS variables from the DOM and builds the typed object.

**File**: `thorg-presentation/src/styling/resolvedVSCodeTheme/VSCodeThemeResolver.ts`

**Key Steps**:
1. Create `VSCodeThemeResolver` class with a single static method:
   ```
   static resolveVSCodeTheme(doc: Document = document): ResolvedVSCodeTheme
   ```
2. Implementation approach:
   - Get `computedStyle = getComputedStyle(doc.documentElement)`
   - Iterate over `VSCODE_CSS_VARIABLE_MAP` entries
   - For each entry: `const rawValue = computedStyle.getPropertyValue(cssVarName).trim()`
   - Map empty string to `undefined`: `const value = rawValue === '' ? undefined : rawValue`
   - Build the nested object by splitting the dot-path key and setting properties at the correct nesting level
3. Return the built object typed as `ResolvedVSCodeTheme`

**Design Decision -- Nested Object Builder**:
Use a helper function `setNestedProperty(obj, dotPath, value)` that splits the path by `.` and traverses/creates intermediate objects. This is the DRY approach -- the map is the single source of truth, and the builder generically handles any nesting depth.

The alternative (building each sub-object explicitly) would duplicate the variable-to-property mapping knowledge. The DRY approach is preferred per project principles.

**Design Decision -- Undefined Handling**:
Only set properties that have non-empty values. If a value resolves to `undefined` (empty CSS var), simply do not set it on the object. TypeScript's optional properties naturally handle this -- missing properties are `undefined`.

This means the resolver:
- Creates an empty object `{}`
- Only adds properties that have actual values
- Sub-objects are only created if at least one child property has a value

This produces a cleaner JSON representation when logged (no `undefined` noise).

**Dependencies**: Phase A (interfaces), Phase B (map)

**Verification**: Tests (Phase D)

---

### Phase D: Unit Tests (VSCodeThemeResolver.test.ts)

**Goal**: Verify resolver behavior with mocked DOM.

**File**: `thorg-presentation/src/styling/resolvedVSCodeTheme/VSCodeThemeResolver.test.ts`

**Test Environment**: vitest + jsdom (the `thorg-presentation/vitest.unittest.config.mts` already configures jsdom)

**Key Steps**:
1. Create a mock `Document` object or use jsdom's document with CSS variables set via `document.documentElement.style.setProperty()`
2. Write tests using GIVEN/WHEN/THEN pattern (matching project conventions seen in `useHeartbeat.test.ts`)

**Test Cases**:

```
describe('VSCodeThemeResolver', () => {

  describe('resolveVSCodeTheme', () => {

    it('GIVEN document with CSS variables set WHEN resolveVSCodeTheme called THEN returns populated theme')
      // Set several CSS vars on document.documentElement.style
      // Call resolveVSCodeTheme(document)
      // Assert specific properties are populated with expected values

    it('GIVEN document with no CSS variables WHEN resolveVSCodeTheme called THEN all categories are undefined')
      // Use clean document (jsdom default -- no CSS vars set)
      // Call resolveVSCodeTheme(document)
      // Assert root category properties are undefined

    it('GIVEN document with partial CSS variables WHEN resolveVSCodeTheme called THEN only set properties are populated')
      // Set only editor.background and editor.foreground
      // Assert editor sub-object has those two properties
      // Assert other categories are undefined

    it('GIVEN CSS variable returns empty string WHEN resolveVSCodeTheme called THEN that property is undefined')
      // Explicitly set a CSS var to empty string
      // Assert the corresponding property is undefined

    it('GIVEN CSS variable with whitespace value WHEN resolveVSCodeTheme called THEN value is trimmed')
      // Set a CSS var to '  #ff0000  '
      // Assert value is trimmed to '#ff0000'

    it('GIVEN deeply nested property (e.g., editor.bracketHighlight.foreground1) WHEN resolveVSCodeTheme called THEN nested object is correctly built')
      // Set --vscode-editorBracketHighlight-foreground1 to a value
      // Assert theme.editor.bracketHighlight.foreground1 has that value

  })

  describe('variable map completeness', () => {

    it('GIVEN VSCODE_CSS_VARIABLE_MAP WHEN inspected THEN all values start with --vscode-')
      // Iterate all map values, assert each starts with '--vscode-'

    it('GIVEN VSCODE_CSS_VARIABLE_MAP WHEN inspected THEN has no duplicate CSS variable names')
      // Assert all values are unique

    it('GIVEN VSCODE_CSS_VARIABLE_MAP WHEN inspected THEN has no duplicate dot-path keys')
      // Assert all keys are unique (inherent in object, but explicit test is good documentation)

  })
})
```

**Dependencies**: Phase A, B, C

**Verification**: `./single_vitest.sh VSCodeThemeResolver.test.ts` or `npm run test` passes

---

### Phase E: ValType Addition

**Goal**: Add `ValType.RESOLVED_VSCODE_THEME` for structured logging.

**File**: `libs/core-shared/asgard-core-shared-ts/src/logging/data/ValType.ts`

**Key Steps**:
1. Add a new static field to the `ValType` class:
   ```typescript
   /** For the resolved VSCode theme data (color values extracted from CSS variables) */
   static RESOLVED_VSCODE_THEME = new ValType('RESOLVED_VSCODE_THEME', UserSpecificity.USER_NON_IDENTIFYING);
   ```

**Design Decision -- UserSpecificity**:
`USER_NON_IDENTIFYING` is correct because:
- The resolved theme values depend on which VSCode theme the user has selected
- This is non-identifying metadata (it reveals theme preference, not identity)
- It is not `USER_AGNOSTIC` because different users will have different themes
- It is not `USER_SPECIFIC` because theme colors alone cannot identify a user

**Dependencies**: None

**Verification**: `./compile.sh` passes

---

### Phase F: Barrel Exports

**Goal**: Export new types and resolver from `thorg-presentation`.

**Files**:
1. `thorg-presentation/src/styling/resolvedVSCodeTheme/index.ts` (new barrel for the directory)
2. `thorg-presentation/src/index.ts` (add re-export)

**Key Steps**:
1. Create `thorg-presentation/src/styling/resolvedVSCodeTheme/index.ts`:
   ```typescript
   export type { ResolvedVSCodeTheme, ResolvedVSCodeBase, ResolvedVSCodeEditor, ... } from './ResolvedVSCodeTheme';
   export { VSCodeThemeResolver } from './VSCodeThemeResolver';
   export { VSCODE_CSS_VARIABLE_MAP } from './vscodeVariableMap';
   ```
   Note: Export interfaces as `export type` (type-only exports for pure interfaces).

2. Add to `thorg-presentation/src/index.ts`:
   ```typescript
   // Export resolved VSCode theme types and resolver
   export * from './styling/resolvedVSCodeTheme';
   ```

**Dependencies**: Phase A, B, C

**Verification**: Consumers can import `{ VSCodeThemeResolver, ResolvedVSCodeTheme }` from `@thorg/presentation`

---

### Phase G: Webview Integration

**Goal**: Call the resolver at webview startup and log the result.

**File**: `webview/thorg/index.tsx`

**Key Steps**:
1. Import `VSCodeThemeResolver` from `@thorg/presentation`
2. Import `Val`, `ValType` from `@thorg/core-shared`
3. After `webviewOutFactory` is created but before `root.render()`, add:
   ```typescript
   // Resolve and log the current VSCode theme CSS variable values
   const resolvedThemeOut = webviewOutFactory.getOutForClass('VSCodeThemeResolver');
   const resolvedTheme = VSCodeThemeResolver.resolveVSCodeTheme();
   resolvedThemeOut.infoNoWaiting(
     'Resolved VSCode theme',
     new Val(resolvedTheme, ValType.RESOLVED_VSCODE_THEME)
   );
   ```
4. This is fire-and-forget logging -- no error handling needed (if getComputedStyle fails, we have bigger problems)

**Design Decision -- Placement**:
Place the resolution call between `webviewOutFactory` creation and `root.render()`. This ensures:
- The logging infrastructure is available
- The DOM is ready (the script runs after `<div id="root">` exists)
- The resolved theme is logged before any React rendering

**Dependencies**: Phase C, E, F

**Verification**: Run the extension (`./run.sh`), open developer tools, confirm JSON log appears. (Ask human to verify.)

---

## 4. Technical Considerations

### Nested Object Builder (Pseudocode)

```
function setNestedProperty(obj, dotPath, value):
  parts = dotPath.split('.')
  current = obj
  for i = 0 to parts.length - 2:
    if current[parts[i]] does not exist:
      current[parts[i]] = {}
    current = current[parts[i]]
  current[parts[last]] = value
```

This handles arbitrary nesting depth. The deepest paths in our interface are 3 levels (e.g., `editor.bracketHighlight.foreground1`).

### Performance
- ~290+ `getPropertyValue` calls: negligible (< 1ms total)
- Object construction: negligible
- JSON.stringify for logging: negligible for ~290 properties
- Called once at startup: no ongoing cost

### CSS Variable Edge Cases
- `getComputedStyle` returns `""` for unset variables -- mapped to `undefined`
- `getComputedStyle` may return values with leading/trailing whitespace -- `.trim()` applied
- Some themes may set variables to `inherit` or `transparent` -- these are valid string values, pass through as-is

---

## 5. Testing Strategy

### Unit Tests (Phase D)
- Mock DOM using jsdom's native document + `document.documentElement.style.setProperty()`
- Test populated, empty, partial, and edge-case scenarios
- Test map completeness invariants (all `--vscode-` prefix, no duplicates)

### Compilation Test
- `./compile.sh` must pass after all changes

### Integration Verification (Manual)
- Run extension with `./run.sh`
- Open webview developer tools
- Confirm "Resolved VSCode theme" JSON appears in logs
- Verify a few known properties match expected values from the active theme

### Existing Tests
- `npm run test` must continue to pass -- no existing tests should be affected

---

## 6. Phase 01 Gap Additions

The rarity report identified variables that popular themes define but our interface omits. The following additions are required:

### HIGH Priority (Tier A gap)
| Variable | Interface Location | CSS Variable |
|---|---|---|
| `editorLineNumber.activeForeground` | `editor.lineNumber.activeForeground` | `--vscode-editorLineNumber-activeForeground` |

This is defined by 9/10 themes and is the most critical gap. Add `activeForeground?: string` alongside the existing `foreground?: string` in the `editor.lineNumber` sub-object.

### MEDIUM Priority (Tier B gaps)
| Variable | Interface Location | CSS Variable |
|---|---|---|
| `editorInlayHint.foreground` | `editor.inlayHint.foreground` | `--vscode-editorInlayHint-foreground` |
| `editorInlayHint.background` | `editor.inlayHint.background` | `--vscode-editorInlayHint-background` |
| `tree.indentGuidesStroke` | `tree.indentGuidesStroke` | `--vscode-tree-indentGuidesStroke` |

For `tree.indentGuidesStroke`: Add a new `ResolvedVSCodeTree` sub-interface and a `readonly tree?: ResolvedVSCodeTree` property to the root interface.

### Skipped (Tier C -- LOW priority)
The remaining ~30 Tier C gaps from Phase 01 are deferred. They can be added incrementally in future phases if needed. They are all defined by only 3-4/10 themes.

---

## 7. File Summary with Absolute Paths

| # | File | Action | Description |
|---|---|---|---|
| 1 | `/usr/local/workplace/.../thorg-presentation/src/styling/resolvedVSCodeTheme/ResolvedVSCodeTheme.ts` | CREATE | All interfaces (~35 sub-interfaces + root) with rarity annotations |
| 2 | `/usr/local/workplace/.../thorg-presentation/src/styling/resolvedVSCodeTheme/vscodeVariableMap.ts` | CREATE | Flat map of ~290+ dot-paths to CSS variable names |
| 3 | `/usr/local/workplace/.../thorg-presentation/src/styling/resolvedVSCodeTheme/VSCodeThemeResolver.ts` | CREATE | Resolver class with static `resolveVSCodeTheme()` |
| 4 | `/usr/local/workplace/.../thorg-presentation/src/styling/resolvedVSCodeTheme/VSCodeThemeResolver.test.ts` | CREATE | Unit tests |
| 5 | `/usr/local/workplace/.../thorg-presentation/src/styling/resolvedVSCodeTheme/index.ts` | CREATE | Directory barrel export |
| 6 | `/usr/local/workplace/.../thorg-presentation/src/index.ts` | MODIFY | Add `export * from './styling/resolvedVSCodeTheme'` |
| 7 | `/usr/local/workplace/.../asgard-core-shared-ts/src/logging/data/ValType.ts` | MODIFY | Add `RESOLVED_VSCODE_THEME` static field |
| 8 | `/usr/local/workplace/.../webview/thorg/index.tsx` | MODIFY | Call resolver + log at startup |

(Paths abbreviated -- full base: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/`)

---

## 8. Recommended Implementation Order

```
1. Phase E: ValType addition (independent, quick)
2. Phase A: Interfaces (foundation, no dependencies)
3. Phase B: CSS Variable Map (depends on A for alignment)
4. Phase C: Resolver (depends on A + B)
5. Phase D: Tests (depends on C)  <-- commit milestone
6. Phase F: Barrel exports (depends on A + B + C)
7. Phase G: Webview integration (depends on C + E + F)  <-- commit milestone
8. Final: ./compile.sh + npm run test  <-- verify everything
```

Commit milestones:
- After Phase D (tests pass): commit "Phase 02: Add ResolvedVSCodeTheme interfaces, resolver, and tests"
- After Phase G (integration): commit "Phase 02: Integrate VSCodeThemeResolver at webview startup"

---

## 9. Acceptance Criteria Checklist

- [ ] All `ResolvedVSCodeTheme` interfaces implemented matching high-level spec + Phase 01 gaps
- [ ] Phase 01 HIGH gap added: `editorLineNumber.activeForeground`
- [ ] Phase 01 MEDIUM gaps added: `editorInlayHint`, `tree.indentGuidesStroke`
- [ ] Rarity tier annotations present on interface properties
- [ ] `VSCODE_CSS_VARIABLE_MAP` covers all ~290+ variables
- [ ] `VSCodeThemeResolver.resolveVSCodeTheme()` reads all CSS variables via `getComputedStyle`
- [ ] Empty CSS values (`""`) mapped to `undefined`
- [ ] `Document` parameter accepted for testability (defaults to global `document`)
- [ ] Unit tests cover: full resolution, no variables, partial variables, empty string, trimming, deep nesting, map completeness
- [ ] `ValType.RESOLVED_VSCODE_THEME` created with `USER_NON_IDENTIFYING` specificity
- [ ] Resolved theme logged to `Out` as JSON at webview startup (before React render)
- [ ] Barrel exports updated in `thorg-presentation/src/index.ts`
- [ ] `./compile.sh` passes
- [ ] `npm run test` passes (all existing tests unaffected)
- [ ] **INVARIANT**: No existing user-facing behaviors changed
- [ ] **INVARIANT**: No existing tests deleted or modified

---

## 10. Open Questions / Decisions Needed

None -- all decisions have been resolved during planning. The implementor has sufficient guidance to proceed.
