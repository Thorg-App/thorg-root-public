# Phase 3: Component Migration - Implementation Plan

## Executive Summary

Migrate ReactFlow components from `thorg-presentation/src/components/ReactFlow/` to `libs/ui/thorg-react-flow/src/`. The migration involves:
- Moving 16 source files (components, edge styling, patterns, POC)
- Adding `@thorg/core-shared` dependency to thorg-react-flow for GraphLinkType types
- Refactoring ReactFlowContainer to use a render prop for LayoutControl (decoupling)
- Setting up re-exports in thorg-presentation for backward compatibility
- Moving tests alongside their sources

**Key Design Decision:** LayoutControl remains in thorg-presentation (general-purpose component). ReactFlowContainer will accept a `renderLayoutControl` prop instead of importing it directly.

---

## 1. Problem Understanding

### Goal
Move all ReactFlow-specific code from `thorg-presentation` to `thorg-react-flow` library while maintaining backward compatibility for existing consumers.

### Constraints
1. LayoutControl and Dropdown components stay in thorg-presentation (general-purpose)
2. Tests must move with their sources and continue to pass
3. Stories decision: keep in thorg-presentation (closer to composition layer, use mock data)
4. Backward compatibility via re-exports required

### Assumptions
- Phase 2 (library infrastructure) is complete
- ThemeProperties is already in `@thorg/core-data-only`
- thorg-react-flow library compiles successfully

---

## 2. High-Level Architecture

### Dependency Graph (After Migration)

```
thorg-presentation
    |
    +---> thorg_thorg-react-flow
    |         |
    |         +---> @thorg/core-data-only  (ThemeProperties)
    |         +---> @thorg/core-shared     (GraphLinkType, RelationshipApiReply, GraphVisualizationApiReply)
    |         +---> @xyflow/react
    |         +---> @dagrejs/dagre
    |
    +---> @thorg/core-shared (for LayoutControl: GridLayoutIcon)
```

### Directory Structure (Target State)

```
libs/ui/thorg-react-flow/src/
  index.ts                          # Public API
  components/
    ReactFlowContainer/
      ReactFlowContainer.tsx        # MODIFIED: accepts renderLayoutControl prop
      ReactFlowContainer.module.css
      index.ts
    EdgePatterns/                   # NEW location (was under edge/patterns)
      EdgePatterns.tsx
      EmbedHierarchyPattern.tsx
      EdgePatterns.test.tsx
      index.ts
  edge/
    EdgeStyleProvider.ts
    BaseEdgeStyleProviderL0.ts
    BaseEdgeStyleProviderL0.test.ts
    ComposedStyleProviderL1.ts
    ComposedStyleProviderL1.test.ts
    types.ts
    index.ts
  layout/
    dagreLayout.ts                  # EXTRACT from ReactFlowContainer
    index.ts
  poc/
    ReactFlowPoc.tsx
```

---

## 3. Migration Order

The migration must respect internal dependencies. Order from leaves to root:

| Order | Component | Rationale |
|-------|-----------|-----------|
| 1 | `edge/types.ts` | No internal deps, pure types |
| 2 | `edge/impl/BaseEdgeStyleProviderL0.ts` + test | Depends only on types |
| 3 | `edge/impl/ComposedStyleProviderL1.ts` + test | Depends on BaseEdgeStyleProviderL0 |
| 4 | `edge/EdgeStyleProvider.ts` | Facade over impl classes |
| 5 | `edge/patterns/EdgePatterns.tsx` + test | Depends on ThemeProperties |
| 6 | `edge/patterns/EmbedHierarchyPattern.tsx` | Depends on ThemeProperties |
| 7 | `layout/dagreLayout.ts` | EXTRACT: pure function, no React deps |
| 8 | `components/ReactFlowContainer.tsx` + CSS | Depends on all above |
| 9 | `poc/ReactFlowPoc.tsx` | Depends on ReactFlowContainer |
| 10 | `index.ts` exports | Wire up public API |

---

## 4. Implementation Phases

### Phase 3.1: Add Missing Dependencies to thorg-react-flow

**Goal:** Ensure thorg-react-flow has all required dependencies.

**File:** `libs/ui/thorg-react-flow/package.json`

**Changes:**
```json
{
  "dependencies": {
    "@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts",
    "@thorg/core-shared": "file:../../core-shared/thorg-core-shared-ts",  // ADD
    "@xyflow/react": "^12.0.0",
    "@dagrejs/dagre": "^1.0.0",
    "react": "^19.2.0",
    "react-dom": "^19.2.0"
  }
}
```

**Verification:** Run `npm install` in thorg-react-flow directory.

---

### Phase 3.2: Migrate Edge Types and Styling

**Goal:** Move edge-related files (types, providers) to thorg-react-flow.

#### 3.2.1 Move edge/types.ts

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/types.ts`
**Dest:** `libs/ui/thorg-react-flow/src/edge/types.ts`

**Import Changes:**
- No changes needed (already imports from `@thorg/core-shared`)

#### 3.2.2 Move BaseEdgeStyleProviderL0

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/impl/BaseEdgeStyleProviderL0.ts`
**Dest:** `libs/ui/thorg-react-flow/src/edge/BaseEdgeStyleProviderL0.ts`

**Import Changes:**
```typescript
// OLD
import { ThemeProperties } from '../../../../../styling/theme.types';
import { RelationshipStyle } from '../types';

// NEW
import { ThemeProperties } from '@thorg/core-data-only';
import { RelationshipStyle } from './types';
```

#### 3.2.3 Move BaseEdgeStyleProviderL0.test.ts

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/impl/BaseEdgeStyleProviderL0.test.ts`
**Dest:** `libs/ui/thorg-react-flow/src/edge/BaseEdgeStyleProviderL0.test.ts`

**Import Changes:**
```typescript
// OLD
import { mockDarkTheme } from '../../../../../test-utils/storybook/mockThemes';

// NEW - CREATE mock themes in thorg-react-flow test utils
import { mockDarkTheme } from '../test/mockThemes';
```

**Action Required:** Copy `mockThemes.ts` to `libs/ui/thorg-react-flow/src/test/mockThemes.ts`

#### 3.2.4 Move ComposedStyleProviderL1

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/impl/ComposedStyleProviderL1.ts`
**Dest:** `libs/ui/thorg-react-flow/src/edge/ComposedStyleProviderL1.ts`

**Import Changes:**
```typescript
// OLD
import { ThemeProperties } from '../../../../../styling/theme.types';
import { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';

// NEW
import { ThemeProperties } from '@thorg/core-data-only';
import { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';
```

#### 3.2.5 Move ComposedStyleProviderL1.test.ts

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/impl/ComposedStyleProviderL1.test.ts`
**Dest:** `libs/ui/thorg-react-flow/src/edge/ComposedStyleProviderL1.test.ts`

**Import Changes:**
```typescript
// OLD
import { ThemeProperties } from '../../../../../styling/theme.types';
import { mockDarkTheme, mockLightTheme } from '../../../../../test-utils/storybook/mockThemes';

// NEW
import { ThemeProperties } from '@thorg/core-data-only';
import { mockDarkTheme, mockLightTheme } from '../test/mockThemes';
```

#### 3.2.6 Move EdgeStyleProvider

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/EdgeStyleProvider.ts`
**Dest:** `libs/ui/thorg-react-flow/src/edge/EdgeStyleProvider.ts`

**Import Changes:**
```typescript
// OLD
import { ThemeProperties } from '../../../../styling/theme.types';
import { BaseEdgeStyleProviderL0 } from './impl/BaseEdgeStyleProviderL0';
import { ComposedStyleProviderL1 } from './impl/ComposedStyleProviderL1';

// NEW
import { ThemeProperties } from '@thorg/core-data-only';
import { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';
import { ComposedStyleProviderL1 } from './ComposedStyleProviderL1';
```

#### 3.2.7 Create edge/index.ts

**File:** `libs/ui/thorg-react-flow/src/edge/index.ts`

```typescript
export { EdgeStyleProvider } from './EdgeStyleProvider';
export { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';
export { ComposedStyleProviderL1 } from './ComposedStyleProviderL1';
export type {
  EdgeStyleConfig,
  RelationshipStyle,
  EdgeStyleInput,
  StyledEdge,
  StyleModifier,
  StyleModifierConfig,
  ModifierType,
} from './types';
```

---

### Phase 3.3: Migrate Edge Patterns

**Goal:** Move EdgePatterns components.

#### 3.3.1 Move EmbedHierarchyPattern

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/patterns/EmbedHierarchyPattern.tsx`
**Dest:** `libs/ui/thorg-react-flow/src/components/EdgePatterns/EmbedHierarchyPattern.tsx`

**Import Changes:**
```typescript
// OLD
import { ThemeProperties } from '../../../../../styling/theme.types';

// NEW
import { ThemeProperties } from '@thorg/core-data-only';
```

#### 3.3.2 Move EdgePatterns

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/patterns/EdgePatterns.tsx`
**Dest:** `libs/ui/thorg-react-flow/src/components/EdgePatterns/EdgePatterns.tsx`

**Import Changes:**
```typescript
// OLD
import { ThemeProperties } from '../../../../../styling/theme.types';
import { EmbedHierarchyPattern } from './EmbedHierarchyPattern';

// NEW
import { ThemeProperties } from '@thorg/core-data-only';
import { EmbedHierarchyPattern } from './EmbedHierarchyPattern';
```

#### 3.3.3 Move EdgePatterns.test.tsx

**Source:** `thorg-presentation/src/components/ReactFlow/container/edge/patterns/EdgePatterns.test.tsx`
**Dest:** `libs/ui/thorg-react-flow/src/components/EdgePatterns/EdgePatterns.test.tsx`

**Import Changes:**
```typescript
// OLD
import { mockLightTheme } from '../../../../../test-utils/storybook/mockThemes';

// NEW
import { mockLightTheme } from '../../test/mockThemes';
```

#### 3.3.4 Create EdgePatterns/index.ts

**File:** `libs/ui/thorg-react-flow/src/components/EdgePatterns/index.ts`

```typescript
export { EdgePatterns } from './EdgePatterns';
export { EmbedHierarchyPattern } from './EmbedHierarchyPattern';
export type { EdgePatternsProps } from './EdgePatterns';
export type { EmbedHierarchyPatternProps } from './EmbedHierarchyPattern';
```

---

### Phase 3.4: Extract Layout Logic

**Goal:** Extract dagre layout logic into a reusable module.

**File:** `libs/ui/thorg-react-flow/src/layout/dagreLayout.ts`

```typescript
import dagre from '@dagrejs/dagre';
import { Node, Edge, Position } from '@xyflow/react';

export const NODE_WIDTH = 172;
export const NODE_HEIGHT = 36;

export type LayoutDirection = 'TB' | 'LR';

/**
 * Applies dagre layout algorithm to position nodes in a directed graph.
 *
 * @param nodes - Array of React Flow nodes to position
 * @param edges - Array of React Flow edges defining connections
 * @param direction - Layout direction: 'TB' (top-bottom) or 'LR' (left-right)
 * @returns Nodes with updated positions and source/target positions
 */
export function applyDagreLayout(
  nodes: Node[],
  edges: Edge[],
  direction: LayoutDirection = 'LR'
): { nodes: Node[]; edges: Edge[] } {
  const isHorizontal = direction === 'LR';
  const dagreGraph = new dagre.graphlib.Graph().setDefaultEdgeLabel(() => ({}));
  dagreGraph.setGraph({ rankdir: direction });

  nodes.forEach((node) => {
    dagreGraph.setNode(node.id, { width: NODE_WIDTH, height: NODE_HEIGHT });
  });

  edges.forEach((edge) => {
    dagreGraph.setEdge(edge.source, edge.target);
  });

  dagre.layout(dagreGraph);

  const layoutedNodes = nodes.map((node) => {
    const nodeWithPosition = dagreGraph.node(node.id);
    return {
      ...node,
      targetPosition: isHorizontal ? Position.Left : Position.Top,
      sourcePosition: isHorizontal ? Position.Right : Position.Bottom,
      position: {
        x: nodeWithPosition.x - NODE_WIDTH / 2,
        y: nodeWithPosition.y - NODE_HEIGHT / 2,
      },
    };
  });

  return { nodes: layoutedNodes, edges };
}
```

**File:** `libs/ui/thorg-react-flow/src/layout/index.ts`

```typescript
export { applyDagreLayout, NODE_WIDTH, NODE_HEIGHT } from './dagreLayout';
export type { LayoutDirection } from './dagreLayout';
```

---

### Phase 3.5: Migrate ReactFlowContainer

**Goal:** Move ReactFlowContainer with render prop refactoring.

#### 3.5.1 Move CSS Module

**Source:** `thorg-presentation/src/components/ReactFlow/container/ReactFlowContainer.module.css`
**Dest:** `libs/ui/thorg-react-flow/src/components/ReactFlowContainer/ReactFlowContainer.module.css`

No changes needed.

#### 3.5.2 Move and Refactor ReactFlowContainer

**Source:** `thorg-presentation/src/components/ReactFlow/container/ReactFlowContainer.tsx`
**Dest:** `libs/ui/thorg-react-flow/src/components/ReactFlowContainer/ReactFlowContainer.tsx`

**Key Changes:**
1. Remove LayoutControl import (stays in thorg-presentation)
2. Add `renderLayoutControl` prop
3. Update all imports

```typescript
import React, { useCallback, useMemo, useState } from 'react';
import {
  ReactFlow,
  Controls,
  MiniMap,
  Background,
  BackgroundVariant,
  Node,
  Edge,
  Panel,
  useNodesState,
  useEdgesState,
  ConnectionLineType,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import { ThemeProperties } from '@thorg/core-data-only';
import { GraphVisualizationApiReply } from '@thorg/core-shared';
import { EdgeStyleProvider } from '../../edge';
import { EdgePatterns } from '../EdgePatterns';
import { applyDagreLayout, LayoutDirection } from '../../layout';
import styles from './ReactFlowContainer.module.css';

// ... getNodeStyle function (unchanged)

// ... transformGraphDataToElements function (unchanged, update EdgeStyleProvider import path)

export interface ReactFlowContainerProps {
  graphData: GraphVisualizationApiReply;
  theme: ThemeProperties;
  /**
   * Render prop for layout control. If not provided, no layout control is shown.
   * @param onLayoutChange - Callback to trigger layout change
   */
  renderLayoutControl?: (onLayoutChange: (direction: LayoutDirection) => void) => React.ReactNode;
}

export const ReactFlowContainer: React.FC<ReactFlowContainerProps> = ({
  graphData,
  theme,
  renderLayoutControl,
}) => {
  // ... same implementation, but use applyDagreLayout from layout module
  // ... replace <LayoutControl onLayoutChange={onLayout} theme={theme} /> with:
  // {renderLayoutControl && renderLayoutControl(onLayout)}
};
```

#### 3.5.3 Create ReactFlowContainer/index.ts

**File:** `libs/ui/thorg-react-flow/src/components/ReactFlowContainer/index.ts`

```typescript
export { ReactFlowContainer } from './ReactFlowContainer';
export type { ReactFlowContainerProps } from './ReactFlowContainer';
```

---

### Phase 3.6: Migrate ReactFlowPoc

**Goal:** Move POC component.

**Source:** `thorg-presentation/src/components/ReactFlow/poc/ReactFlowPoc.tsx`
**Dest:** `libs/ui/thorg-react-flow/src/poc/ReactFlowPoc.tsx`

**Import Changes:**
```typescript
// OLD
import { ThemeProperties } from '../../../styling/theme.types';
import { ReactFlowContainer } from '../container';

// NEW
import { ThemeProperties } from '@thorg/core-data-only';
import { ReactFlowContainer } from '../components/ReactFlowContainer';
```

---

### Phase 3.7: Create Test Utilities

**Goal:** Create mock themes for thorg-react-flow tests.

**File:** `libs/ui/thorg-react-flow/src/test/mockThemes.ts`

Copy content from `thorg-presentation/src/test-utils/storybook/mockThemes.ts`.

**DRY Violation Rationale:**
This duplication is intentional and acceptable per the 80/20 principle:
- Creating a `@thorg/test-utils` package for one ~150-line file is over-engineering
- The mock data is test-only and changes infrequently (tied to `ThemeProperties` interface)
- Library independence is valuable for isolated development and testing
- If more shared test utilities emerge, consolidation can happen then

Add this comment at the top of the copied file:
```typescript
/**
 * Mock theme data for thorg-react-flow tests.
 *
 * NOTE: This is intentionally duplicated from thorg-presentation/src/test-utils/storybook/mockThemes.ts
 * Rationale: Creating a shared test-utils package for one file is over-engineering (80/20 principle).
 * If more shared test utilities are needed, consolidate then.
 */
```

---

### Phase 3.8: Wire Up Public API

**Goal:** Create the public API barrel file.

**File:** `libs/ui/thorg-react-flow/src/index.ts`

```typescript
/**
 * Top-level barrel for thorg-react-flow.
 *
 * Re-exports the public API for React Flow graph visualization components.
 */

// Components
export { ReactFlowContainer } from './components/ReactFlowContainer';
export type { ReactFlowContainerProps } from './components/ReactFlowContainer';

// Edge patterns
export { EdgePatterns, EmbedHierarchyPattern } from './components/EdgePatterns';
export type { EdgePatternsProps, EmbedHierarchyPatternProps } from './components/EdgePatterns';

// Edge styling
export { EdgeStyleProvider, BaseEdgeStyleProviderL0, ComposedStyleProviderL1 } from './edge';
export type {
  EdgeStyleConfig,
  RelationshipStyle,
  EdgeStyleInput,
  StyledEdge,
  StyleModifier,
  StyleModifierConfig,
  ModifierType,
} from './edge';

// Layout
export { applyDagreLayout, NODE_WIDTH, NODE_HEIGHT } from './layout';
export type { LayoutDirection } from './layout';

// POC (optional, for demos)
export { ReactFlowPoc } from './poc/ReactFlowPoc';
```

---

### Phase 3.9: Update thorg-presentation

**Goal:** Add dependency and create re-exports.

#### 3.9.1 Update package.json

**File:** `thorg-presentation/package.json`

```json
{
  "dependencies": {
    "@thorg/core-data-only": "*",
    "@thorg/core-shared": "*",
    "thorg_thorg-react-flow": "file:../libs/ui/thorg-react-flow"
  }
}
```

#### 3.9.2 Update Re-exports

**File:** `thorg-presentation/src/components/ReactFlow/index.ts`

```typescript
/**
 * Re-exports from thorg-react-flow for backward compatibility.
 * New consumers should import directly from 'thorg_thorg-react-flow'.
 */
export {
  ReactFlowContainer,
  ReactFlowPoc,
  EdgePatterns,
  EmbedHierarchyPattern,
  EdgeStyleProvider,
  applyDagreLayout,
} from 'thorg_thorg-react-flow';

export type {
  ReactFlowContainerProps,
  EdgePatternsProps,
  EmbedHierarchyPatternProps,
  EdgeStyleConfig,
  RelationshipStyle,
  EdgeStyleInput,
  StyledEdge,
  LayoutDirection,
} from 'thorg_thorg-react-flow';
```

#### 3.9.3 Update container/index.ts (Re-export Chain)

**File:** `thorg-presentation/src/components/ReactFlow/container/index.ts`

After migration, this file becomes a thin re-export from the library:

```typescript
/**
 * Re-export ReactFlowContainer from thorg-react-flow for backward compatibility.
 * Consumers using `import { ReactFlowContainer } from './container'` will continue to work.
 */
export { ReactFlowContainer } from 'thorg_thorg-react-flow';
export type { ReactFlowContainerProps } from 'thorg_thorg-react-flow';
```

#### 3.9.4 Update Stories to Use LayoutControl

**File:** `thorg-presentation/src/components/ReactFlow/container/ReactFlowContainer.stories.tsx`

Update to pass `renderLayoutControl` prop:

```typescript
import { LayoutControl } from '../../common';
// ...

export const HierarchicalNotes: Story = {
  args: {
    graphData: mockGraphVisualizationData,
    theme: mockDarkTheme,
    renderLayoutControl: (onLayoutChange) => (
      <LayoutControl onLayoutChange={onLayoutChange} theme={mockDarkTheme} />
    ),
  },
};
```

---

### Phase 3.10: Delete Old Files

**Goal:** Remove migrated files from thorg-presentation.

**Files to Delete (ONLY after verification):**
```
thorg-presentation/src/components/ReactFlow/container/
  ReactFlowContainer.tsx
  ReactFlowContainer.module.css
  edge/
    EdgeStyleProvider.ts
    types.ts
    index.ts
    impl/
      BaseEdgeStyleProviderL0.ts
      BaseEdgeStyleProviderL0.test.ts
      ComposedStyleProviderL1.ts
      ComposedStyleProviderL1.test.ts
    patterns/
      EdgePatterns.tsx
      EdgePatterns.test.tsx
      EmbedHierarchyPattern.tsx
      index.ts
thorg-presentation/src/components/ReactFlow/poc/
  ReactFlowPoc.tsx
```

**Keep:**
```
thorg-presentation/src/components/ReactFlow/
  index.ts                           # Re-exports from library
  container/
    index.ts                         # Re-exports from library (see 3.9.3)
    ReactFlowContainer.stories.tsx   # Stories stay
  poc/
    ReactFlowPoc.stories.tsx         # Stories stay
```

---

## 5. Import Mapping Reference

| Old Import (thorg-presentation internal) | New Import |
|------------------------------------------|------------|
| `../../../styling/theme.types` | `@thorg/core-data-only` |
| `../../../../../styling/theme.types` | `@thorg/core-data-only` |
| `./impl/BaseEdgeStyleProviderL0` | `./BaseEdgeStyleProviderL0` |
| `./impl/ComposedStyleProviderL1` | `./ComposedStyleProviderL1` |
| `../../common` (LayoutControl) | Removed - use render prop |
| `../container` | `../components/ReactFlowContainer` |
| `./edge` | `../../edge` |
| `./edge/patterns` | `../EdgePatterns` |
| `./ReactFlowContainer.module.css` | `./ReactFlowContainer.module.css` (no change) |

---

## 6. Testing Strategy

### Unit Tests
1. Run thorg-react-flow tests after each phase: `cd libs/ui/thorg-react-flow && npm run test:unit:run`
2. Ensure all tests pass before proceeding to next phase

### Integration Verification
1. After Phase 3.9, run: `npm run compile:presentation`
2. Run full test suite: `npm run test`
3. Run `./compile.sh` from thorg-vscode root

### Visual Verification
1. Run Storybook: `npm run storybook`
2. Navigate to ReactFlow stories
3. Verify graph renders correctly with proper styling

### Edge Cases to Test
- Empty graph data
- Large graph (500+ nodes)
- Theme switching (dark/light)
- Layout direction switching (TB/LR)
- **renderLayoutControl prop behavior:**
  - Without prop: should render graph without layout control
  - With prop: should render the provided control and pass onLayoutChange callback

---

## 7. Acceptance Criteria Checklist

- [ ] All ReactFlow-related code lives in thorg-react-flow
- [ ] thorg-react-flow has correct dependencies in package.json
- [ ] thorg-presentation depends on thorg-react-flow via package.json
- [ ] Re-exports exist in thorg-presentation for backward compatibility
- [ ] All existing tests pass in their new locations
- [ ] `./compile.sh` succeeds
- [ ] ReactFlowContainer accepts `renderLayoutControl` prop
- [ ] Stories demonstrate LayoutControl integration
- [ ] Visual verification: ReactFlow renders correctly
- [ ] No orphaned files remain in thorg-presentation
- [ ] container/index.ts updated to re-export from library

---

## 8. Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| CSS module path issues | Build failure | Verify CSS imports work before deleting old files |
| React version mismatch | Runtime errors | vite.config.ts alias already configured |
| Missing test utilities | Test failures | Copy mockThemes.ts early in Phase 3.7 |
| Import path typos | Compile errors | Use TypeScript strict mode, verify each file compiles |
| Stories break | Visual regression | Keep stories in thorg-presentation, update imports only |

---

## 9. Commit Strategy

Create incremental commits at these milestones:
1. After Phase 3.1: "Phase 3.1: Add @thorg/core-shared dependency to thorg-react-flow"
2. After Phase 3.2-3.3: "Phase 3.2-3.3: Migrate edge styling to thorg-react-flow"
3. After Phase 3.4: "Phase 3.4: Extract dagre layout logic"
4. After Phase 3.5-3.6: "Phase 3.5-3.6: Migrate ReactFlowContainer and POC"
5. After Phase 3.7-3.8: "Phase 3.7-3.8: Wire up public API and test utilities"
6. After Phase 3.9: "Phase 3.9: Update thorg-presentation dependencies and re-exports"
7. After Phase 3.10: "Phase 3.10: Remove migrated files from thorg-presentation"

---

## 10. Follow-up Items (Out of Scope)

These items are noted for future work but are outside the scope of this migration:

1. **console.warn in transformGraphDataToElements**: Replace with proper logging using `Out` interface (tracked separately)
2. **High-level plan documentation update**: Update `react_flow_move-high-level.md` to show `@thorg/core-shared` dependency (the implementor should do this as part of Phase 3.1)

---

## Revision History

### Revision 1 (2026-02-03)

**Changes based on Plan Review feedback:**

1. **Clarified `container/index.ts` handling** (Must Address)
   - Added Phase 3.9.3 with explicit instructions for updating `container/index.ts` to re-export from the library
   - Updated Phase 3.10 "Keep" section to reference the new re-export behavior
   - Added to Acceptance Criteria checklist

2. **Documented DRY violation rationale for mockThemes.ts** (Should Address)
   - Added explicit rationale in Phase 3.7 explaining why duplication is acceptable (80/20 principle)
   - Added template comment to include in the copied file

3. **Added renderLayoutControl test cases** (Should Address)
   - Added test cases to Section 6 (Testing Strategy) under "Edge Cases to Test"

4. **Confirmed @thorg/core-shared dependency is correct** (Evaluate and Decide)
   - The plan correctly uses `@thorg/core-shared` based on actual code imports (GraphLinkType, RelationshipApiReply, GraphVisualizationApiReply)
   - Added note in Section 10 (Follow-up Items) that high-level plan documentation needs updating (not a plan change, just documentation sync)

5. **Added CSS module path to import mapping** (Minor Suggestion)
   - Added `./ReactFlowContainer.module.css` entry to Section 5 (Import Mapping Reference)
