# ARCHITECTURE Private Context

## Session State

- **Date**: 2026-02-03
- **Task**: Design architecture for splitting ReactFlow into new library
- **Status**: COMPLETE - Public design document created

## Key Findings from Exploration

### Current ReactFlow Location
- Path: `thorg-presentation/src/components/ReactFlow/`
- Files: ReactFlowContainer, edge styling system (5+ files), POC component
- CSS: Module CSS for container styling

### External Dependencies
- `@xyflow/react` - ReactFlow library
- `@dagrejs/dagre` - Graph layout algorithm
- `@thorg/core-shared` - For `GraphVisualizationApiReply` type

### Internal Dependencies (Problematic)
- `ThemeProperties` from `../../../styling/theme.types` - **BLOCKER for clean extraction**
- `LayoutControl` from `../../common` - **Can be worked around with callback pattern**

### Type Location Discovery
- `GraphVisualizationApiReply` is in `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/graph/`
- It's exported via `@thorg/core-shared`
- The type depends on `RelationshipApiReply` and `GraphApiNodeReply`

### Existing Library Patterns
1. **thorg-wysiwyg-editor-ts** (complex):
   - Has gradle (idea plugin only)
   - Uses `file:` deps to: `@asgard/core-shared`, `@thorg/core-data-only`, `thorg_thorg-react-primitives`
   - npm name pattern: `thorg_thorg-XXX`

2. **thorg-react-primitives** (simple):
   - No gradle files
   - Pure UI primitives
   - Only React deps

### Gradle Integration Pattern
```kotlin
val npmInstallEditorLib = tasks.register<Exec>("npmInstallEditorLib") {
    commandLine(npmCmd(), "install")
    workingDir = file("libs/ui/thorg-wysiwyg-editor-ts")
    mustRunAfter(npmInstall)  // Critical: after root npm install
}
```

## Design Decision Rationale

### Why Option A (new thorg-ui-shared-ts)?

1. **ThemeProperties is cross-cutting**: Used by ReactFlow, potentially by other UI libs
2. **Avoids circular deps**: presentation -> react-flow -> presentation would be bad
3. **DRY**: No type duplication across libraries
4. **Future-proof**: Other UI libs can use shared theme types

### Rejected Alternatives

1. **Type duplication**: Violates DRY, sync headache
2. **Move ThemeProperties to core-data-only**: Theme is UI-specific, doesn't belong in data layer
3. **Keep ThemeProperties in presentation**: Creates awkward dep direction

## Implementation Notes for Next Agent

### Order of Operations
1. Create `thorg-ui-shared-ts` FIRST (ThemeProperties extraction)
2. Create `thorg-react-flow` SECOND (depends on ui-shared)
3. Update `thorg-presentation` THIRD (depends on both)
4. Update root gradle LAST (orchestration)

### Files to Move (exact paths)
From `thorg-presentation/src/`:
- `styling/theme.types.ts` -> `thorg-ui-shared-ts/src/theme/ThemeProperties.ts`
- `components/ReactFlow/container/ReactFlowContainer.tsx` -> keep same relative path in new lib
- `components/ReactFlow/container/ReactFlowContainer.module.css` -> same
- `components/ReactFlow/container/edge/*` -> `thorg-react-flow/src/edge/`
- `components/ReactFlow/poc/*` -> `thorg-react-flow/src/poc/`
- `components/ReactFlow/index.ts` -> `thorg-react-flow/src/index.ts`

### Import Changes Needed in ReactFlowContainer
Before:
```typescript
import { LayoutControl } from '../../common';
import { ThemeProperties } from '../../../styling/theme.types';
```

After:
```typescript
import { ThemeProperties } from 'thorg_thorg-ui-shared-ts';
// LayoutControl removed - use callback pattern instead
```

### Component Interface Change
```typescript
// Before
interface ReactFlowContainerProps {
  graphData: GraphVisualizationApiReply;
  theme: ThemeProperties;
}

// After - add layout control slot or callback
interface ReactFlowContainerProps {
  graphData: GraphVisualizationApiReply;
  theme: ThemeProperties;
  renderLayoutControl?: (onLayoutChange: (dir: 'TB' | 'LR') => void) => React.ReactNode;
}
```

### Vite Config Pattern (from wysiwyg-editor)
```typescript
resolve: {
  alias: {
    'react': path.resolve(__dirname, 'node_modules/react'),
    'react-dom': path.resolve(__dirname, 'node_modules/react-dom'),
  },
},
optimizeDeps: {
  include: ['@asgard/core-shared'],  // CJS compat
},
```

## Potential Issues to Watch

1. **CSS module handling**: Vite config may need CSS module plugin
2. **React version mismatch**: Use alias pattern consistently
3. **Test setup**: Copy `test/setup.ts` from wysiwyg-editor
4. **Edge types import `GraphLinkType`**: This is from `@thorg/core-shared` - verify it's in core-data-only

## Verification Steps
After implementation:
1. `./compile.sh` passes
2. `npm run test:presentation` passes
3. Stories still render in Storybook
4. Graph visualization works in VSCode extension
