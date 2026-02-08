# Phase 3: Component Migration - Public Context

## Status: PLAN REVISION 1 COMPLETE

## Summary

Revised the plan based on reviewer feedback. All issues addressed:

### Must Address (Done)
1. **Clarified `container/index.ts` handling** - Added Phase 3.9.3 with explicit re-export instructions

### Should Address (Done)
2. **Documented DRY violation for mockThemes.ts** - Added rationale in Phase 3.7 explaining 80/20 principle
3. **Added renderLayoutControl test cases** - Added to Section 6 Testing Strategy

### Evaluate and Decide (Done)
4. **Confirmed @thorg/core-shared dependency is correct** - Plan uses correct imports based on actual code; high-level plan needs doc update (noted in Follow-up Items)

## Key Architecture Decisions

1. **LayoutControl decoupling via render prop** - ReactFlowContainer accepts `renderLayoutControl` prop instead of importing LayoutControl directly
2. **Stories stay in thorg-presentation** - Closer to composition layer, uses mock data
3. **mockThemes.ts duplication is acceptable** - Creating `@thorg/test-utils` for one file violates 80/20
4. **Flattened edge/ structure** - No `impl/` subdirectory (simpler than high-level plan)

## Dependencies After Migration

```
thorg-react-flow
    +---> @thorg/core-data-only  (ThemeProperties)
    +---> @thorg/core-shared     (GraphLinkType, RelationshipApiReply, GraphVisualizationApiReply)
    +---> @xyflow/react
    +---> @dagrejs/dagre
```

## Breaking Change

`ReactFlowContainer` now requires explicit `renderLayoutControl` prop for layout controls:

```typescript
// Before (direct import)
<ReactFlowContainer graphData={data} theme={theme} />

// After (render prop pattern)
<ReactFlowContainer
  graphData={data}
  theme={theme}
  renderLayoutControl={(onLayoutChange) => (
    <LayoutControl onLayoutChange={onLayoutChange} theme={theme} />
  )}
/>
```

## Files That Remain in thorg-presentation

After migration:
- `ReactFlow/index.ts` - Re-exports from library
- `ReactFlow/container/index.ts` - Re-exports from library
- `ReactFlow/container/ReactFlowContainer.stories.tsx` - Stories
- `ReactFlow/poc/ReactFlowPoc.stories.tsx` - Stories

## Revision History

### Revision 1 (2026-02-03)
- Addressed all reviewer feedback
- Added Phase 3.9.3 for container/index.ts handling
- Documented mockThemes.ts DRY rationale
- Added renderLayoutControl test cases
- Added Follow-up Items section for out-of-scope items
