# Phase 3: Component Migration

**Parent:** [react_flow_move-high-level.md](../../react_flow_move-high-level.md)

**Depends on:** Phase 2 (Library infrastructure must exist)

## Goal

Move ReactFlow components from `thorg-presentation` to `thorg-react-flow` and wire up dependencies.

## Context

With the library infrastructure in place, we now move the actual ReactFlow components. This is the core migration work.

## Sub-tasks

### 3.1 Move Components to thorg-react-flow

Move the following from `thorg-presentation` to `thorg-react-flow/src/`:

| Source (thorg-presentation) | Destination (thorg-react-flow) |
|-----------------------------|--------------------------------|
| `components/ReactFlowContainer/ReactFlowContainer.tsx` | `src/components/ReactFlowContainer/ReactFlowContainer.tsx` |
| `components/ReactFlowContainer/ReactFlowContainer.module.css` | `src/components/ReactFlowContainer/ReactFlowContainer.module.css` |
| `components/EdgePatterns/EdgePatterns.tsx` | `src/components/EdgePatterns/EdgePatterns.tsx` |
| `components/EdgePatterns/EmbedHierarchyPattern.tsx` | `src/components/EdgePatterns/EmbedHierarchyPattern.tsx` |
| `edge/EdgeStyleProvider.ts` | `src/edge/EdgeStyleProvider.ts` |
| `edge/BaseEdgeStyleProviderL0.ts` | `src/edge/BaseEdgeStyleProviderL0.ts` |
| `edge/ComposedStyleProviderL1.ts` | `src/edge/ComposedStyleProviderL1.ts` |
| `edge/types.ts` | `src/edge/types.ts` |
| Layout logic (extract from ReactFlowContainer) | `src/layout/dagreLayout.ts` |
| `poc/ReactFlowPoc.tsx` (optional) | `src/poc/ReactFlowPoc.tsx` |

### 3.2 Create Index Files

**src/index.ts:**
```typescript
// Components
export { ReactFlowContainer } from './components/ReactFlowContainer';
export type { ReactFlowContainerProps } from './components/ReactFlowContainer';

// Edge patterns
export { EdgePatterns, EmbedHierarchyPattern } from './components/EdgePatterns';

// Edge styling
export { EdgeStyleProvider } from './edge/EdgeStyleProvider';
export { BaseEdgeStyleProviderL0 } from './edge/BaseEdgeStyleProviderL0';
export { ComposedStyleProviderL1 } from './edge/ComposedStyleProviderL1';
export type { EdgeStyle, EdgeStyleConfig } from './edge/types';

// Layout
export { applyDagreLayout } from './layout/dagreLayout';
```

**Create index.ts for each subdirectory** as barrel files.

### 3.3 Add Dependency to thorg-presentation

```json
// thorg-presentation/package.json
{
  "dependencies": {
    "thorg_thorg-react-flow": "file:../libs/ui/thorg-react-flow"
  }
}
```

### 3.4 Update thorg-presentation Imports

Update all internal imports to use the new library:

```typescript
// Before
import { ReactFlowContainer } from './components/ReactFlowContainer';

// After
import { ReactFlowContainer } from 'thorg_thorg-react-flow';
```

### 3.5 Add Re-exports for Backward Compatibility

```typescript
// thorg-presentation/src/components/ReactFlow/index.ts
export { ReactFlowContainer } from 'thorg_thorg-react-flow';
export type { ReactFlowContainerProps } from 'thorg_thorg-react-flow';
```

This ensures existing consumers of `thorg-presentation` ReactFlow exports continue to work.

### 3.6 Remove Old Files from thorg-presentation

**Only after verifying imports work:**
- Delete moved component files
- Delete moved edge files
- Clean up any orphaned imports

## Testing

- [ ] Unit tests for migrated components pass in new location
- [ ] `thorg-react-flow` compiles: `cd libs/ui/thorg-react-flow && npm run build`
- [ ] `thorg-presentation` compiles with new dependency
- [ ] Existing consumers of `thorg-presentation` ReactFlow exports still work
- [ ] Visual verification: ReactFlow renders correctly in webview
- [ ] Run presentation tests: `npm run test:presentation`

## Exit Criteria

- [ ] All ReactFlow code lives in `thorg-react-flow`
- [ ] `thorg-presentation` depends on `thorg-react-flow`
- [ ] Re-exports in place for backward compatibility
- [ ] No orphaned files in `thorg-presentation`
- [ ] All tests pass

## What Stays in thorg-presentation

These components stay (they are general-purpose, not ReactFlow-specific):
- `LayoutControl` component
- `Dropdown` component
- Other views (QuickQueryView, QuickSearchView, etc.)
- Storybook stories

## Files to Move

From `thorg-presentation/src/`:
- `components/ReactFlowContainer/*`
- `components/EdgePatterns/*`
- `edge/*`
- Relevant layout utilities
- `poc/ReactFlowPoc.tsx` (if exists)

## Files to Modify

- `thorg-presentation/package.json` (add dependency)
- `thorg-presentation/src/components/ReactFlow/index.ts` (re-exports)
- Various import statements in `thorg-presentation`

## Risks

| Risk | Mitigation |
|------|------------|
| Import path confusion | Systematic search-and-replace |
| CSS module paths | Verify CSS imports work in new location |
| React version mismatch | Use vite alias pattern (see wysiwyg-editor) |
