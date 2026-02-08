# Architecture: Split ReactFlow into New Library

## Problem

Extract ReactFlow components from `thorg-presentation` into a dedicated library at `libs/ui/thorg-react-flow` to improve modularity and allow independent development/testing of graph visualization functionality.

## Approach (Simplified)

Create a single new library `thorg-react-flow` that depends on `@thorg/core-data-only` for both `GraphVisualizationApiReply` and `ThemeProperties` types. This keeps the mental model simple - all data types live in `core-data-only`.

**Why this is simpler than creating `thorg-ui-shared-ts`:**
- One fewer library to create and maintain
- `core-data-only` is explicitly for "interfaces, types, and data classes only"
- `ThemeProperties` is pure data (no logic) - fits perfectly
- Simpler dependency graph

### Alternatives Considered

| Approach | Pros | Cons |
|----------|------|------|
| **ThemeProperties → core-data-only** (chosen) | Simplest; reuses existing library | Mixes "core" and "UI" types |
| Create `thorg-ui-shared-ts` | Clean separation | Extra library overhead |
| Duplicate types | Self-contained | Violates DRY |

**Decision:** Put `ThemeProperties` in `@thorg/core-data-only`. The conceptual purity of separating "core" vs "UI" types isn't worth an extra library.

---

## Architecture

### Components

| Component | Responsibility |
|-----------|----------------|
| `@thorg/core-data-only` | All shared data types (`ThemeProperties`, `GraphVisualizationApiReply`, etc.) |
| `thorg-react-flow` | ReactFlow graph visualization, edge styling, layout algorithms |
| `thorg-presentation` | Composition layer; re-exports react-flow; owns application-specific views |

### Dependency Graph

```
thorg-presentation
    |
    +---> thorg-react-flow
              |
              +---> @thorg/core-data-only  (ThemeProperties)
              +---> @thorg/core-shared     (GraphLinkType, RelationshipApiReply, GraphVisualizationApiReply)
              +---> @xyflow/react
              +---> @dagrejs/dagre
```

### Directory Structure

```
libs/ui/
  thorg-react-flow/              # NEW
    package.json
    vite.config.ts
    tsconfig.json
    tsconfig.app.json
    tsconfig.node.json
    eslint.config.js
    build.gradle.kts             # Minimal (idea plugin only)
    settings.gradle.kts
    src/
      index.ts                   # Public API
      components/
        ReactFlowContainer/
          ReactFlowContainer.tsx
          ReactFlowContainer.module.css
          index.ts
        EdgePatterns/
          EdgePatterns.tsx
          EmbedHierarchyPattern.tsx
          index.ts
      edge/
        EdgeStyleProvider.ts
        BaseEdgeStyleProviderL0.ts
        ComposedStyleProviderL1.ts
        types.ts
        index.ts
      layout/
        dagreLayout.ts           # Extract layout logic
        index.ts
      poc/                       # Optional: keep POC for demos
        ReactFlowPoc.tsx
    e2e/                         # Playwright tests
```

### package.json for thorg-react-flow

```json
{
  "name": "thorg_thorg-react-flow",
  "private": true,
  "version": "0.0.0",
  "type": "module",
  "exports": {
    ".": {
      "types": "./src/index.ts",
      "import": "./src/index.ts"
    }
  },
  "scripts": {
    "dev": "vite",
    "build": "tsc -b && vite build",
    "lint": "eslint .",
    "test": "vitest run && playwright test",
    "test:unit": "vitest",
    "test:unit:run": "vitest run",
    "test:e2e": "playwright test"
  },
  "dependencies": {
    "@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts",
    "@xyflow/react": "^12.0.0",
    "@dagrejs/dagre": "^1.0.0",
    "react": "^19.2.0",
    "react-dom": "^19.2.0"
  },
  "devDependencies": {
    "@vitejs/plugin-react": "^5.1.1",
    "@playwright/test": "^1.58.0",
    "@testing-library/react": "^16.3.1",
    "happy-dom": "^20.3.4",
    "typescript": "~5.9.3",
    "vite": "^7.2.4",
    "vitest": "^4.0.17"
  }
}
```

### Gradle Integration

Add to root `build.gradle.kts`:

```kotlin
// Task to run npm install for thorg-react-flow
val npmInstallReactFlow = tasks.register<Exec>("npmInstallReactFlow") {
    description = "Runs npm install for thorg-react-flow library"
    group = "build"
    commandLine(npmCmd(), "install")
    workingDir = file("libs/ui/thorg-react-flow")
    mustRunAfter(npmInstall)  // After root install (core-data-only available)
}

// Update prepareBuild to include new library
val prepareBuild = tasks.register("prepareBuild") {
    // ... existing deps ...
    dependsOn(npmInstallReactFlow)
    dependsOn(npmInstallEditorLib)
}

// Update idea plugin excludeDirs and sourceDirs
idea {
    module {
        excludeDirs = setOf(
            // ... existing ...
            file("libs/ui/thorg-react-flow/.ai_out"),
            file("libs/ui/thorg-react-flow/.tmp"),
            file("libs/ui/thorg-react-flow/dist"),
            file("libs/ui/thorg-react-flow/node_modules"),
        )
        sourceDirs = setOf(
            // ... existing ...
            file("libs/ui/thorg-react-flow/src"),
        )
    }
}
```

---

## What Moves vs Stays

**Moves to `@thorg/core-data-only`:**
- `ThemeProperties` interface (refactored with logical groupings)

**Moves to `thorg-react-flow`:**
- `ReactFlowContainer.tsx` + CSS module
- All edge styling (`EdgeStyleProvider`, `BaseEdgeStyleProviderL0`, `ComposedStyleProviderL1`)
- Edge patterns (`EdgePatterns.tsx`, `EmbedHierarchyPattern.tsx`)
- Edge types (`types.ts`)
- POC component (optional)

**Stays in `thorg-presentation`:**
- `LayoutControl` component (general-purpose dropdown control)
- `Dropdown` component
- Other components (QuickQueryView, QuickSearchView, etc.)
- Re-export of ReactFlow components for backward compatibility

---

## Step 0: Refactor ThemeProperties (Pre-requisite)

Before moving `ThemeProperties` to `core-data-only`, refactor the flat structure into logical groupings.

### Current (Flat - 52 lines)

```typescript
export interface ThemeProperties {
  backgroundColor: string;
  textColor: string;
  // ... 50 more flat properties
}
```

### Target (Grouped)

```typescript
// ============================================================================
// Root Theme Interface
// ============================================================================
export interface ThemeProperties {
  core: CoreTheme;
  typography: TypographyTheme;
  input: InputTheme;
  spacing: SpacingTheme;
  error: ErrorTheme;
  transitions: TransitionsTheme;
  borders: BordersTheme;
  minimap: MinimapTheme;
  edge: EdgeTheme;
}

// ============================================================================
// Core Theme
// ============================================================================
export interface CoreTheme {
  backgroundColor: string;
  textColor: string;
  textOpacity: TextOpacityTheme;
  highlightBackgroundColor: string;
  highlightTextColor: string;
  borderColor: string;
}

export interface TextOpacityTheme {
  secondary: string;
  tertiary: string;
}

// ============================================================================
// Typography Theme
// ============================================================================
export interface TypographyTheme {
  fontFamily: string;
  fontSize: FontSizeTheme;
  fontWeight: FontWeightTheme;
  lineHeightBase: string;
}

export interface FontSizeTheme {
  small: string;
  medium: string;
  large: string;
}

export interface FontWeightTheme {
  medium: string;
  bold: string;
}

// ============================================================================
// Input Theme
// ============================================================================
export interface InputTheme {
  backgroundColor: string;
  textColor: string;
  placeholderColor: string;
  borderColor: string;
  listItemHoverBackgroundColor: string;
  resultsListMaxHeight: string;
}

// ============================================================================
// Spacing Theme
// ============================================================================
export interface SpacingTheme {
  small: string;
  medium: string;
  large: string;
  xLarge: string;
}

// ============================================================================
// Error Theme
// ============================================================================
export interface ErrorTheme {
  color: string;
  borderColor: string;
}

// ============================================================================
// Transitions Theme
// ============================================================================
export interface TransitionsTheme {
  durationShort: string;
  timingFunctionDefault: string;
}

// ============================================================================
// Borders Theme
// ============================================================================
export interface BordersTheme {
  widthDefault: string;
  radiusDefault: string;
}

// ============================================================================
// Minimap Theme
// ============================================================================
export interface MinimapTheme {
  background: string;
  slider: MinimapSliderTheme;
  foregroundOpacity: string;
}

export interface MinimapSliderTheme {
  background: string;
  hoverBackground: string;
}

// ============================================================================
// Edge Theme
// ============================================================================
export interface EdgeTheme {
  stroke: EdgeStrokeTheme;
  pattern: EdgePatternTheme;
  decorationShadow: string;
}

export interface EdgeStrokeTheme {
  default: string;
  emphasis: string;
  faded: string;
}

export interface EdgePatternTheme {
  primary: string;
  secondary: string;
}
```

### Benefits of Grouping

1. **Discoverability**: IDE autocomplete shows `theme.edge.stroke.` for stroke-related properties
2. **SRP**: Each sub-interface has a single concern
3. **Extensibility**: Adding new theme properties is clearer (which group?)
4. **Documentation**: Group names are self-documenting

### Access Patterns (Before → After)

```typescript
// Typography
theme.fontSizeSmall      → theme.typography.fontSize.small
theme.fontWeightBold     → theme.typography.fontWeight.bold

// Core
theme.textOpacitySecondary → theme.core.textOpacity.secondary

// Edge
theme.edgeStrokeEmphasis → theme.edge.stroke.emphasis
theme.edgePatternPrimary → theme.edge.pattern.primary

// Minimap
theme.minimapSliderBackground → theme.minimap.slider.background
```

---

## Migration Path for thorg-presentation

```typescript
// thorg-presentation/package.json - add dependency
{
  "dependencies": {
    "thorg_thorg-react-flow": "file:../libs/ui/thorg-react-flow"
  }
}

// thorg-presentation/src/components/ReactFlow/index.ts - re-export
export { ReactFlowContainer } from 'thorg_thorg-react-flow';
export type { ReactFlowContainerProps } from 'thorg_thorg-react-flow';

// thorg-presentation/src/styling/theme.types.ts - re-export from core-data-only
export { ThemeProperties } from '@thorg/core-data-only';
```

---

## Trade-offs and Risks

| Risk | Mitigation |
|------|------------|
| ThemeProperties refactoring touches 16+ files | Mechanical change; update all usages systematically |
| Build order complexity | Explicit `mustRunAfter` chains in gradle |
| React version alignment | Vite alias pattern (from wysiwyg-editor) |
| LayoutControl coupling | Pass layout callback; keep controls in presentation |

---

## Open Questions (Resolved)

1. **LayoutControl location**: Use callback pattern - `ReactFlowContainer` accepts `renderLayoutControl` prop
2. **Storybook**: Keep stories in `thorg-presentation` for now

---

## Implementation Phases

Each phase is designed for an agent iteration with sub-planning. Complete each phase fully (including testing) before proceeding to the next.

---

### Phase 1: ThemeProperties Refactoring & Migration

**Goal:** Refactor `ThemeProperties` from flat structure to logical groupings, then move to `@thorg/core-data-only`.

**Sub-tasks:**
1. Refactor `ThemeProperties` into logical groupings (as specified in "Step 0: Refactor ThemeProperties" section above)
2. Update all usages across `thorg-presentation` to use new nested access patterns
3. Move refactored `ThemeProperties` to `@thorg/core-data-only`
4. Update imports in `thorg-presentation` to use `@thorg/core-data-only`
5. Add re-export in `thorg-presentation` for backward compatibility if needed

**Testing:**
- Unit tests for new sub-interfaces (ensure type completeness)
- Verify existing theme consumers compile without errors
- Run `thorg-presentation` tests to ensure no regressions
- Visual spot-check: components still render with correct styling

**Exit criteria:** All theme usages updated, tests pass, no compile errors.

---

### Phase 2: Library Infrastructure & Build Integration

**Goal:** Create `thorg-react-flow` library structure with full build integration.

**Sub-tasks:**
1. Create directory structure at `libs/ui/thorg-react-flow/`
2. Create configuration files:
   - `package.json` (as specified in architecture section)
   - `tsconfig.json`, `tsconfig.app.json`, `tsconfig.node.json`
   - `vite.config.ts`
   - `eslint.config.js`
   - `build.gradle.kts` (minimal, idea plugin only)
   - `settings.gradle.kts`
3. Create stub `src/index.ts` with placeholder exports
4. Update root `build.gradle.kts`:
   - Add `npmInstallReactFlow` task
   - Update `prepareBuild` dependencies
   - Update IDEA `excludeDirs` and `sourceDirs`
5. Run `npm install` in new library to verify dependency resolution

**Testing:**
- Verify `npm install` succeeds for `thorg-react-flow`
- Verify library compiles with stub exports (`npm run build`)
- Verify IDEA indexes the new source directory
- Run `./compile.sh` to ensure build pipeline still works

**Exit criteria:** Empty library builds successfully, integrated into build pipeline.

---

### Phase 3: Component Migration [DONE]

**Goal:** Move ReactFlow components from `thorg-presentation` to `thorg-react-flow` and wire up dependencies.

**Note:** Implementation required `@thorg/core-shared` dependency (not just `@thorg/core-data-only`) for `GraphLinkType`, `RelationshipApiReply`, and `GraphVisualizationApiReply` types.

**Sub-tasks:**
1. Move components to `thorg-react-flow/src/`:
   - `components/ReactFlowContainer/` (container + CSS module)
   - `components/EdgePatterns/` (EdgePatterns.tsx, EmbedHierarchyPattern.tsx)
   - `edge/` (EdgeStyleProvider, BaseEdgeStyleProviderL0, ComposedStyleProviderL1, types.ts)
   - `layout/dagreLayout.ts`
   - `poc/ReactFlowPoc.tsx` (optional)
2. Update `thorg-react-flow/src/index.ts` with public exports
3. Add `thorg-react-flow` dependency to `thorg-presentation/package.json`
4. Update `thorg-presentation` to import from `thorg-react-flow`
5. Add re-exports in `thorg-presentation` for backward compatibility:
   ```typescript
   // thorg-presentation/src/components/ReactFlow/index.ts
   export { ReactFlowContainer } from 'thorg_thorg-react-flow';
   export type { ReactFlowContainerProps } from 'thorg_thorg-react-flow';
   ```
6. Remove old files from `thorg-presentation` (only after imports verified)

**Testing:**
- Unit tests for migrated components pass in new location
- `thorg-presentation` compiles with new dependency
- Existing consumers of `thorg-presentation` ReactFlow exports still work
- Visual verification: ReactFlow renders correctly in webview

**Exit criteria:** All ReactFlow code lives in `thorg-react-flow`, `thorg-presentation` uses it via dependency.

---

### Phase 4: Integration Verification & Cleanup [DONE]

**Goal:** Full system verification and cleanup of any migration artifacts.

**Sub-tasks:**
1. Run `./compile.sh` and fix any remaining import issues
2. Run full test suite (`npm run test`)
3. Run VSCode extension tests (`npm run test:vscode`)
4. Clean up any dead code or unused imports
5. Verify Storybook still works (if applicable)
6. Update any documentation references

**Testing:**
- Full compile succeeds: `./compile.sh`
- All unit tests pass: `npm run test`
- All VSCode tests pass: `npm run test:vscode`
- E2E test (if available): manually test ReactFlow in running extension
- Build extension: `./build.sh` succeeds

**Exit criteria:** All tests pass, extension builds and runs correctly, no dead code remaining.

**Completion Notes:**
- Fixed ES Module vs CommonJS conflict in `thorg-react-flow/package.json`
- Created unified CSS copy script (`scripts/copy-css-files.js`) - DRY improvement
- Refactored `WriteVSCodeThemeDevSubCommand` for testability (SRP)
- All verification checks passed
