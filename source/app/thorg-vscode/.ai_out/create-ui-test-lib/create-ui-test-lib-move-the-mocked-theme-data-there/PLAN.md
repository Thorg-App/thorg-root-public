# Implementation Plan: Create thorg-ui-test-tools Library

## Problem Understanding

### Goal
Eliminate code duplication by creating a shared test utilities library `thorg-ui-test-tools` containing mock theme data used by tests and Storybook stories across multiple UI libraries.

### Current State
Two duplicate mock theme files exist:
- `libs/ui/thorg-react-flow/src/test/mockThemes.ts`
- `thorg-presentation/src/test-utils/storybook/mockThemes.ts`

Both files are functionally identical (~155 lines each) containing `mockLightTheme` and `mockDarkTheme` objects implementing `ThemeProperties` from `@thorg/core-data-only`.

### Key Constraint
- Library classification: **Purple** (React-free for now, but under `libs/ui/` to allow future React dependency if needed)
- Must be a **devDependency** for consuming libraries (test utilities only)

### Dependencies
The mock themes have a single dependency:
```typescript
import { ThemeProperties } from '@thorg/core-data-only';
```

### Consumers (24 files across 2 libraries)
1. **libs/ui/thorg-react-flow** (4 files)
   - `src/components/EdgePatterns/EdgePatterns.test.tsx`
   - `src/edge/BaseEdgeStyleProviderL0.test.ts`
   - `src/edge/ComposedStyleProviderL1.test.ts`
   - `src/test/mockThemes.ts` (to be deleted)

2. **thorg-presentation** (20 files)
   - `src/test-utils/storybook/mockThemes.ts` (to be deleted)
   - Various `*.stories.tsx` and `*.test.tsx` files

---

## High-Level Architecture

### Library Structure
```
libs/ui/thorg-ui-test-tools/
├── package.json
├── tsconfig.json
├── tsconfig.app.json
├── tsconfig.node.json
├── CLAUDE.md
└── src/
    ├── index.ts           # Barrel export
    └── mockThemes.ts      # Mock theme data
```

### Dependency Graph (After Change)
```
thorg-react-flow ----devDep----> thorg-ui-test-tools ----dep----> @thorg/core-data-only
thorg-presentation --devDep----> thorg-ui-test-tools ----dep----> @thorg/core-data-only
```

### Package Naming Convention
Following existing pattern: `thorg_thorg-ui-test-tools` (matches `thorg_thorg-react-flow`, `thorg_thorg-react-primitives`)

---

## Implementation Phases

### Phase 1: Create Library Structure

**Goal:** Scaffold the new library with proper configuration files.

**Components Affected:** None (new files only)

**Key Steps:**
1. Create directory: `libs/ui/thorg-ui-test-tools/`
2. Create `package.json` with:
   - `name`: `thorg_thorg-ui-test-tools`
   - `private`: true
   - `type`: module
   - Dependency on `@thorg/core-data-only` (file reference)
   - **No devDependencies** (minimal library)
3. Create `tsconfig.json` referencing `tsconfig.app.json` and `tsconfig.node.json`
4. Create `tsconfig.app.json` with bundler mode config (copy from thorg-react-primitives)
5. Create `tsconfig.node.json` for build tooling

**Dependencies:** None

**Verification:**
- Directory structure matches specification
- TypeScript compiles without errors

### Phase 2: Migrate Mock Themes

**Goal:** Move mock theme code into the new library.

**Components Affected:** New library source files

**Key Steps:**
1. Create `src/mockThemes.ts`:
   - Copy content from `thorg-presentation/src/test-utils/storybook/mockThemes.ts`
   - Update import to use `@thorg/core-data-only` file path reference
   - Remove duplicate rationale comment (no longer relevant)
2. Create `src/index.ts`:
   - Re-export `mockLightTheme` and `mockDarkTheme`

**Dependencies:** Phase 1 complete

**Verification:**
- `npm run compile` succeeds from `libs/ui/thorg-ui-test-tools/`
- Exports are correctly typed

### Phase 3: Update Consumer Libraries

**Goal:** Point all consumers to the new shared library.

**Components Affected:**
- `libs/ui/thorg-react-flow/package.json`
- `thorg-presentation/package.json`
- 22 source files with import statements

**Key Steps:**
1. Add `thorg_thorg-ui-test-tools` as devDependency in `libs/ui/thorg-react-flow/package.json`:
   ```json
   "devDependencies": {
     "thorg_thorg-ui-test-tools": "file:../thorg-ui-test-tools",
     ...
   }
   ```
2. Add `thorg_thorg-ui-test-tools` as devDependency in `thorg-presentation/package.json`:
   ```json
   "devDependencies": {
     "thorg_thorg-ui-test-tools": "file:../libs/ui/thorg-ui-test-tools",
     ...
   }
   ```
3. Update imports in **thorg-react-flow** test files (3 files):
   ```typescript
   // FROM:
   import { mockDarkTheme } from '../test/mockThemes';
   // TO:
   import { mockDarkTheme, mockLightTheme } from 'thorg_thorg-ui-test-tools';
   ```
4. Update imports in **thorg-presentation** files (20 files):
   ```typescript
   // FROM:
   import { mockLightTheme, mockDarkTheme } from '../../../test-utils/storybook';
   // TO:
   import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';
   ```

**Dependencies:** Phase 2 complete

**Verification:**
- `npm run compile` succeeds in root
- `npm run test` passes for both libraries

### Phase 4: Clean Up Duplicates

**Goal:** Remove the now-redundant mock theme files.

**Components Affected:**
- `libs/ui/thorg-react-flow/src/test/mockThemes.ts` (delete)
- `thorg-presentation/src/test-utils/storybook/mockThemes.ts` (delete)
- `thorg-presentation/src/test-utils/storybook/index.ts` (delete or update)

**Key Steps:**
1. Delete `libs/ui/thorg-react-flow/src/test/mockThemes.ts`
2. Delete `thorg-presentation/src/test-utils/storybook/mockThemes.ts`
3. Delete `thorg-presentation/src/test-utils/storybook/index.ts` (if only re-exports mockThemes)
4. If `test-utils/storybook/` directory becomes empty, delete it

**Dependencies:** Phase 3 complete and verified

**Verification:**
- No references to deleted files remain
- All tests pass
- `./compile.sh` succeeds

### Phase 5: Documentation Updates

**Goal:** Update project documentation to reflect the new library.

**Components Affected:**
- `libs/ui/thorg-ui-test-tools/CLAUDE.md` (create)
- `dendron_notes/thorg-vault/t.int.ts.thorg-vscode.diagram.layering.md` (update)

**Key Steps:**
1. Create `CLAUDE.md` for new library with:
   - Layer classification: **Purple** (React-compatible, NodeJS-free)
   - Dependencies section
   - Purpose: Test utilities for UI libraries
   - Usage examples
2. Update layering diagram:
   - Add `thorg-ui-test-tools` to "Presentation Layer" subgraph
   - Add dependency edge: `thorg-ui-test-tools --> thorg-core-data-only-ts`
   - Add `thorg-ui-test-tools` to reactDependent class (for future React capability)
   - Note: No edges FROM other libraries since this is a devDependency (not shown in production diagram)

**Dependencies:** Phase 4 complete

**Verification:**
- CLAUDE.md follows project conventions
- Mermaid diagram renders correctly
- Documentation is accurate

---

## Technical Considerations

### Package.json Structure
```json
{
  "name": "thorg_thorg-ui-test-tools",
  "private": true,
  "version": "0.0.0",
  "type": "module",
  "exports": {
    ".": {
      "types": "./src/index.ts",
      "import": "./src/index.ts"
    }
  },
  "dependencies": {
    "@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts"
  }
}
```

**Note:** No `scripts` section needed initially. Library is consumed via file reference, not built separately.

### Import Path Update Pattern
For thorg-presentation files, the import paths vary by depth:
- `../../test-utils/storybook` -> `thorg_thorg-ui-test-tools`
- `../../../test-utils/storybook` -> `thorg_thorg-ui-test-tools`

All become the same unified import.

### TypeScript Configuration
The library uses bundler mode (`moduleResolution: "bundler"`) matching other `libs/ui/` libraries. This allows:
- Direct `.ts` imports via `exports` field
- No build step required for consumption

---

## Testing Strategy

### Key Scenarios to Test
1. **Import Resolution:** Verify all 22 consumer files compile with new import
2. **Type Correctness:** Ensure `mockLightTheme` and `mockDarkTheme` still satisfy `ThemeProperties`
3. **Test Execution:** Run full test suite for both consuming libraries

### Integration Points
- `npm run test` in `libs/ui/thorg-react-flow`
- `npm run test` in `thorg-presentation` (via root `npm run test:presentation`)

### Edge Cases
- Ensure no circular dependencies introduced
- Verify storybook still builds: `npm run build-storybook`

---

## Acceptance Criteria

1. [ ] New library exists at `libs/ui/thorg-ui-test-tools/`
2. [ ] `mockLightTheme` and `mockDarkTheme` exported from library
3. [ ] All 22 consumer files updated to import from new library
4. [ ] Old duplicate files deleted
5. [ ] `./compile.sh` passes
6. [ ] `npm run test` passes for all affected libraries
7. [ ] `npm run build-storybook` passes
8. [ ] CLAUDE.md created for new library
9. [ ] Layering diagram updated in thorg-vault
10. [ ] No `test/mockThemes.ts` or `test-utils/storybook/mockThemes.ts` files exist

---

## Open Questions / Decisions Needed

None - all requirements are clear.

---

## File Reference Summary

### Files to Create
- `libs/ui/thorg-ui-test-tools/package.json`
- `libs/ui/thorg-ui-test-tools/tsconfig.json`
- `libs/ui/thorg-ui-test-tools/tsconfig.app.json`
- `libs/ui/thorg-ui-test-tools/tsconfig.node.json`
- `libs/ui/thorg-ui-test-tools/CLAUDE.md`
- `libs/ui/thorg-ui-test-tools/src/index.ts`
- `libs/ui/thorg-ui-test-tools/src/mockThemes.ts`

### Files to Modify
- `libs/ui/thorg-react-flow/package.json` (add devDependency)
- `thorg-presentation/package.json` (add devDependency)
- 3 files in `libs/ui/thorg-react-flow/src/` (update imports)
- 19 files in `thorg-presentation/src/` (update imports)
- `dendron_notes/thorg-vault/t.int.ts.thorg-vscode.diagram.layering.md`

### Files to Delete
- `libs/ui/thorg-react-flow/src/test/mockThemes.ts`
- `thorg-presentation/src/test-utils/storybook/mockThemes.ts`
- `thorg-presentation/src/test-utils/storybook/index.ts`
