# Phase 3: Component Migration - Private Context

## Actual File Structure (Discovered)

The actual structure differs slightly from the task doc. Here's the real layout:

```
thorg-presentation/src/components/ReactFlow/
  index.ts                              # exports poc and container
  container/
    ReactFlowContainer.tsx              # Main component
    ReactFlowContainer.module.css       # CSS module
    ReactFlowContainer.stories.tsx      # Storybook
    index.ts                            # barrel
    edge/
      EdgeStyleProvider.ts              # Facade
      types.ts                          # Type definitions
      index.ts                          # barrel
      impl/
        BaseEdgeStyleProviderL0.ts      # Base provider
        BaseEdgeStyleProviderL0.test.ts
        ComposedStyleProviderL1.ts      # Composition layer
        ComposedStyleProviderL1.test.ts
      patterns/
        EdgePatterns.tsx                # SVG pattern container
        EdgePatterns.test.tsx
        EmbedHierarchyPattern.tsx       # Specific pattern
        index.ts                        # barrel
  poc/
    ReactFlowPoc.tsx                    # POC wrapper
    ReactFlowPoc.stories.tsx
```

## Import Analysis

### External Dependencies
- `@xyflow/react`: React Flow library (Controls, MiniMap, Background, etc.)
- `@dagrejs/dagre`: Layout algorithm
- `@thorg/core-shared`: GraphLinkType, GraphVisualizationApiReply, RelationshipApiReply
- `@thorg/core-data-only`: ThemeProperties (already there from Phase 1)

### Internal Dependencies (within ReactFlow/)
- ReactFlowContainer imports:
  - `../../common` (LayoutControl) - MUST DECOUPLE
  - `../../../styling/theme.types` -> will become `@thorg/core-data-only`
  - `./edge` (EdgeStyleProvider)
  - `./edge/patterns` (EdgePatterns)

- EdgeStyleProvider imports:
  - `./types`
  - `../../../../styling/theme.types`
  - `./impl/BaseEdgeStyleProviderL0`
  - `./impl/ComposedStyleProviderL1`

- BaseEdgeStyleProviderL0 imports:
  - `../types`
  - `../../../../../styling/theme.types`
  - `@thorg/core-shared` (GraphLinkType)

- ComposedStyleProviderL1 imports:
  - `../types`
  - `../../../../../styling/theme.types`
  - `./BaseEdgeStyleProviderL0`
  - `@thorg/core-shared` (GraphLinkType)

- EdgePatterns imports:
  - `../../../../../styling/theme.types`
  - `./EmbedHierarchyPattern`

- EmbedHierarchyPattern imports:
  - `../../../../../styling/theme.types`

- ReactFlowPoc imports:
  - `../../../styling/theme.types`
  - `../container` (ReactFlowContainer)
  - `@thorg/core-shared` (GraphVisualizationApiReply)

## Test Dependencies

Tests import from:
- `../../../../../test-utils/storybook/mockThemes` (mockDarkTheme, mockLightTheme)
- `@thorg/core-shared` (GraphLinkType)
- vitest (describe, it, expect, beforeEach)

mockThemes.ts imports ThemeProperties from `@thorg/core-data-only`.

## Story Dependencies

Stories import from:
- `../../../storybookUtil/mock/mockNotePreviews`
- `../../../storybookUtil/mock/mockGraphVisualizationData`
- `../../../test-utils/storybook/mockThemes`
- `@storybook/react`

Stories use mock data specific to thorg-presentation's storybook setup.

## thorg-react-flow Current State

Phase 2 created the library with:
- Empty placeholder directories: components/, edge/, layout/, poc/
- Stub index.ts with `export {}`
- Full build infrastructure (vite.config.ts, tsconfig, eslint)
- Dependencies: @thorg/core-data-only, @xyflow/react, @dagrejs/dagre, react
- Missing: @thorg/core-shared (needs to be added)

## Key Technical Details

### CSS Module Handling
- CSS modules work with Vite out of the box
- Import as: `import styles from './ReactFlowContainer.module.css'`
- Usage: `className={styles.container}`

### React Flow Style Import
- `import '@xyflow/react/dist/style.css'` - Required for React Flow styling
- This needs to be in ReactFlowContainer or imported by consumers

### vite.config.ts React Alias
Already configured to resolve React to single instance:
```typescript
resolve: {
  alias: {
    'react': path.resolve(__dirname, 'node_modules/react'),
    'react-dom': path.resolve(__dirname, 'node_modules/react-dom'),
  },
},
```

### Test Setup
thorg-react-flow has test setup at `src/test/setup.ts`
Uses happy-dom environment for fast DOM testing.

## Notes for Implementer

1. **Order matters**: Follow the migration order strictly to avoid import errors
2. **Test after each phase**: Run tests before moving to next component
3. **Don't delete until verified**: Keep old files until imports work
4. **CSS module**: Should work without changes, but verify
5. **@xyflow/react CSS**: Include the style import in the component
6. **mockThemes duplication**: Acceptable for test independence (80/20 principle)

## Revision 1 Notes (2026-02-03)

### Reviewer Feedback Addressed

1. **container/index.ts handling** - Added Phase 3.9.3 with explicit re-export from library. This keeps backward compatibility for consumers importing from `./container`.

2. **DRY violation for mockThemes.ts** - Added explicit rationale in Phase 3.7. Creating a shared test-utils package for one 150-line file is over-engineering per 80/20 principle. Added template comment for the copied file.

3. **renderLayoutControl test cases** - Added to Section 6. Two test scenarios: without prop (no control rendered) and with prop (control rendered, callback passed).

4. **@thorg/core-shared vs @thorg/core-data-only** - Confirmed plan is correct. The actual code imports `GraphLinkType`, `RelationshipApiReply`, `GraphVisualizationApiReply` from `@thorg/core-shared`. The high-level plan documentation showing only `@thorg/core-data-only` needs updating (noted in Follow-up Items).

### What Stayed the Same

- Migration order (leaves to root)
- Render prop pattern for LayoutControl
- Stories stay in thorg-presentation
- Layout extraction to separate module
- Flattened edge/ structure (no impl/ subdirectory)
