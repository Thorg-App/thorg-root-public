# Planner Private State

## Analysis Summary

### Codebase Investigation Completed
- [x] Examined both duplicate mockThemes.ts files
- [x] Verified they are functionally identical (same ThemeProperties structure)
- [x] Identified all 24 consumer files via grep
- [x] Reviewed package.json patterns from existing libs/ui libraries
- [x] Checked tsconfig patterns (bundler mode for ui libs)
- [x] Reviewed layering diagram structure

### Key Findings

1. **Duplicate files are identical** - Light theme matches, dark theme matches. Only difference is a comment in thorg-react-flow version explaining the intentional duplication.

2. **Consumer breakdown:**
   - thorg-react-flow: 3 test files + 1 source (mockThemes.ts to delete)
   - thorg-presentation: 19 story/test files + 1 source (mockThemes.ts to delete) + 1 index.ts

3. **Package.json patterns:**
   - thorg-react-primitives uses `exports` with direct TS imports (no dist)
   - thorg-react-flow uses `exports` with dist (has compile step)
   - New library should follow thorg-react-primitives pattern (simpler)

4. **tsconfig patterns:**
   - Both libs use `tsconfig.app.json` with bundler moduleResolution
   - Both reference `tsconfig.node.json` for build tooling

5. **File path references:**
   - thorg-react-flow to core-data-only: `../../core-shared/thorg-core-data-only-ts`
   - thorg-presentation to thorg-react-flow: `../libs/ui/thorg-react-flow`

### Import Update Mapping

**thorg-react-flow files:**
```
src/components/EdgePatterns/EdgePatterns.test.tsx
  FROM: import { mockLightTheme } from '../../test/mockThemes';
  TO:   import { mockLightTheme } from 'thorg_thorg-ui-test-tools';

src/edge/BaseEdgeStyleProviderL0.test.ts
  FROM: import { mockDarkTheme } from '../test/mockThemes';
  TO:   import { mockDarkTheme } from 'thorg_thorg-ui-test-tools';

src/edge/ComposedStyleProviderL1.test.ts
  FROM: import { mockDarkTheme } from '../test/mockThemes';
  TO:   import { mockDarkTheme } from 'thorg_thorg-ui-test-tools';
```

**thorg-presentation files (all use same pattern):**
```
  FROM: import { mockLightTheme, mockDarkTheme } from '../../test-utils/storybook';
  TO:   import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';
```
(or `../../../test-utils/storybook` depending on depth)

### Diagram Update Required

Add to "Presentation Layer" subgraph:
```mermaid
thorg-ui-test-tools
thorg-ui-test-tools --> thorg-core-data-only-ts
```

Add to reactDependent class list.

Note: devDependency edges typically not shown in architecture diagrams (they're not runtime dependencies).

## Risks / Concerns
- None identified. Straightforward consolidation task.

## State for Next Session
If this plan is executed incrementally:
- Phase currently in progress: (none started)
- Blockers: None
