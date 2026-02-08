# Phase 3: Update Imports and Remove Aliases - Implementation Plan

## Problem Understanding

### Goal
Update all TypeScript import statements from the old library names to the new `@thorg/*` package names, and remove redundant webpack aliases and tsconfig paths that are no longer needed (npm workspaces handle resolution automatically).

### Context from Prior Phases
- **Phase 1**: Added `package.json` files to each TypeScript library with `@thorg/*` names
- **Phase 2**: Enabled npm workspaces in root `package.json`, linking the packages

### Constraints
- Must maintain backward compatibility during migration (no breaking changes)
- Tests must pass at each step
- Webpack, TypeScript, Vitest, and Storybook must all continue working

### Assumptions
- npm workspaces are correctly configured and `npm install` has been run
- The `@thorg/*` packages resolve correctly via node_modules symlinks
- `thorg-test-tools-ts` is NOT part of the workspace (no package.json, not imported elsewhere)

---

## High-Level Architecture

### Import Mapping Table

| Old Name | New Package Name | Used In |
|----------|------------------|---------|
| `thorg-core-shared-ts` | `@thorg/core-shared` | 170+ files across all directories |
| `thorg-core-ts` | `@thorg/core` | 60+ files in src/, thorg-core-ts itself |
| `thorg-presentation` | `@thorg/presentation` | 4 files in src/ and webview/ |
| `thorg-vscode-shared-ts` | `@thorg/vscode-shared` | 8 files in src/ and webview/ |
| `ThorgKotlinMP-thorgCoreShared` | `@thorg/kotlin-core-shared` | 3 files in thorg-core-shared-ts/ |
| `ThorgKotlinMP-thorgCoreNodeJS` | `@thorg/kotlin-core-nodejs` | 1 file in src/ |

### Files to Modify

**Configuration Files:**
1. `webpack.config.js` - Remove TS library aliases, keep KotlinJS aliases
2. `tsconfig.json` (root) - Remove TS library paths, keep KotlinJS path
3. `thorg-core-ts/tsconfig.json` - Remove paths section
4. `thorg-core-shared-ts/tsconfig.json` - Remove paths section (has KotlinJS only)
5. `thorg-presentation/tsconfig.json` - Remove TS library paths, keep thorg-test-tools-ts
6. `thorg-vscode-shared-ts/tsconfig.json` - Remove paths section
7. `webview/tsconfig.json` - Remove TS library paths, keep KotlinJS path
8. `.storybook/main.ts` - Update aliases to use new names
9. All `vitest.*.config.mts` files (12 files) - Remove/update aliases

**Source Files (by directory):**
- `src/` - ~90 files with imports from old names
- `thorg-core-ts/src/` - ~80 files importing from `thorg-core-shared-ts`
- `thorg-presentation/src/` - ~20 files importing from `thorg-core-shared-ts`
- `thorg-vscode-shared-ts/src/` - ~10 files importing from `thorg-core-shared-ts`
- `webview/` - ~5 files with imports

---

## Implementation Phases

### Phase 3.1: Update Source File Imports

**Goal:** Update all import statements to use new `@thorg/*` package names

**Components Affected:** All TypeScript source files

**Key Steps:**
1. Update imports in `thorg-core-shared-ts/src/` files (KotlinJS imports only)
   - Replace `ThorgKotlinMP-thorgCoreShared` with `@thorg/kotlin-core-shared`

2. Update imports in `thorg-vscode-shared-ts/src/` files
   - Replace `thorg-core-shared-ts` with `@thorg/core-shared`

3. Update imports in `thorg-core-ts/src/` files
   - Replace `thorg-core-shared-ts` with `@thorg/core-shared`

4. Update imports in `thorg-presentation/src/` files
   - Replace `thorg-core-shared-ts` with `@thorg/core-shared`
   - Replace `thorg-core-ts` with `@thorg/core` (if any)

5. Update imports in `src/` files (main VSCode extension)
   - Replace `thorg-core-shared-ts` with `@thorg/core-shared`
   - Replace `thorg-core-ts` with `@thorg/core`
   - Replace `thorg-presentation` with `@thorg/presentation`
   - Replace `thorg-vscode-shared-ts` with `@thorg/vscode-shared`
   - Replace `ThorgKotlinMP-thorgCoreNodeJS` with `@thorg/kotlin-core-nodejs`

6. Update imports in `webview/` files
   - Replace `thorg-core-shared-ts` with `@thorg/core-shared`
   - Replace `thorg-presentation` with `@thorg/presentation`
   - Replace `thorg-vscode-shared-ts` with `@thorg/vscode-shared`

**Sed Commands (for reference):**
```bash
# Example command structure (run from thorg-vscode root):
find ./thorg-core-shared-ts/src -name "*.ts" -exec sed -i "s/from 'ThorgKotlinMP-thorgCoreShared'/from '@thorg\/kotlin-core-shared'/g" {} \;
find ./thorg-vscode-shared-ts/src -name "*.ts" -exec sed -i "s/from 'thorg-core-shared-ts'/from '@thorg\/core-shared'/g" {} \;
# ... etc for each directory and package
```

**Dependencies:** None (can start immediately)

**Verification:**
```bash
# After each sub-step, run compilation for affected library
npm run compile:core-shared  # after step 1
npm run compile:vscode-shared  # after step 2
npm run compile:core  # after step 3
npm run compile:presentation  # after step 4
npm run compile  # after steps 5-6 (full compile)
```

---

### Phase 3.2: Update TSConfig Paths

**Goal:** Remove redundant tsconfig paths for TS libraries (keep KotlinJS paths)

**Components Affected:** All tsconfig.json files

**Key Steps:**
1. **`thorg-core-shared-ts/tsconfig.json`**
   - Keep `ThorgKotlinMP-thorgCoreShared` path (maps to local kotlin-libs)
   - Update to new name: `@thorg/kotlin-core-shared`

2. **`thorg-vscode-shared-ts/tsconfig.json`**
   - Remove entire `paths` section (only had `thorg-core-shared-ts`)
   - Remove `baseUrl` if no longer needed

3. **`thorg-core-ts/tsconfig.json`**
   - Remove entire `paths` section (only had `thorg-core-shared-ts`)
   - Remove `baseUrl` if no longer needed

4. **`thorg-presentation/tsconfig.json`**
   - Remove `thorg-core-shared-ts` and `thorg-core-ts` paths
   - Keep `thorg-test-tools-ts` path (not a workspace package)

5. **`webview/tsconfig.json`**
   - Remove all TS library paths
   - Keep `ThorgKotlinMP-thorgCoreShared` path, update to `@thorg/kotlin-core-shared`

6. **`tsconfig.json` (root)**
   - Remove all TS library paths (`thorg-core-ts`, `thorg-core-shared-ts`, `thorg-presentation`, `thorg-vscode-shared-ts`, `thorg-test-tools-ts`)
   - Keep `ThorgKotlinMP-thorgCoreNodeJS` path, update to `@thorg/kotlin-core-nodejs`

**Dependencies:** Phase 3.1 must be complete

**Verification:**
```bash
npm run compile  # Full compilation should still work
```

---

### Phase 3.3: Update Webpack Aliases

**Goal:** Remove redundant webpack aliases for TS libraries, keep KotlinJS aliases

**Components Affected:** `webpack.config.js`

**Key Steps:**
1. In `extensionConfig.resolve.alias`:
   - Remove: `thorg-core-ts`, `thorg-core-shared-ts`, `thorg-vscode-shared-ts`, `thorg-presentation`, `thorg-test-tools-ts`
   - Keep: `ThorgKotlinMP-thorgCoreNodeJS`, update to `@thorg/kotlin-core-nodejs`

2. In `webviewConfig.resolve.alias`:
   - Remove: `thorg-core-ts`, `thorg-core-shared-ts`, `thorg-vscode-shared-ts`, `thorg-presentation`
   - Remove: `-src` aliases (`thorg-core-ts-src`, `thorg-core-shared-ts-src`, `thorg-presentation-src`)
   - Keep: `ThorgKotlinMP-thorgCoreShared`, update to `@thorg/kotlin-core-shared`

**Dependencies:** Phase 3.2 must be complete

**Verification:**
```bash
npm run compile  # Webpack build should succeed
```

---

### Phase 3.4: Update Storybook Configuration

**Goal:** Update Storybook aliases to use new package names

**Components Affected:** `.storybook/main.ts`

**Key Steps:**
1. Update `webpackFinal` aliases:
   - Change `thorg-core-ts` to `@thorg/core` (still pointing to src for hot reload)
   - Change `thorg-core-shared-ts` to `@thorg/core-shared` (still pointing to src)
   - Change `thorg-presentation` to `@thorg/presentation` (still pointing to src)

2. Update `module.rules` include paths (no changes needed - paths are filesystem paths)

**Note:** Storybook aliases point to `src` directories for hot reloading during development. This is intentional and should be preserved.

**Dependencies:** Phase 3.1 must be complete

**Verification:**
```bash
npm run build-storybook  # Should build without errors
```

---

### Phase 3.5: Update Vitest Configurations

**Goal:** Remove redundant Vitest aliases (npm workspaces will handle resolution)

**Components Affected:** All 12 `vitest.*.config.mts` files

**Key Steps:**
1. **`src/vitest.unittest.config.mts`**
   - Remove all aliases in `resolve.alias` section

2. **`src/vitest.integtest.config.mts`**
   - Remove all aliases (if any)

3. **`thorg-core-ts/vitest.unittest.config.mts`**
   - Remove `thorg-core-shared-ts` alias

4. **`thorg-core-ts/vitest.integtest.config.mts`**
   - Remove aliases (if any)

5. **`thorg-presentation/vitest.unittest.config.mts`**
   - Remove `thorg-core-shared-ts` alias

6. **`thorg-vscode-shared-ts/vitest.unittest.config.mts`**
   - Remove `thorg-core-shared-ts` alias

7. **All other vitest configs** - Check and remove aliases if present

**Dependencies:** Phase 3.1 must be complete

**Verification:**
```bash
npm run test  # All tests should pass
```

---

### Phase 3.6: Update Exports in Index Files

**Goal:** Ensure `src/index.ts` re-exports use new names

**Components Affected:** `src/index.ts`

**Key Steps:**
1. Update the re-export statement from `thorg-core-ts` to `@thorg/core`:
   ```typescript
   // Before: export * from 'thorg-core-ts';
   // After:  export * from '@thorg/core';
   ```

**Dependencies:** Phase 3.1 must be complete

**Verification:**
```bash
npm run compile
```

---

## Technical Considerations

### Regex Patterns for Find/Replace

```regex
# For import statements:
from 'thorg-core-shared-ts'    ->  from '@thorg/core-shared'
from "thorg-core-shared-ts"    ->  from "@thorg/core-shared"
from 'thorg-core-ts'           ->  from '@thorg/core'
from "thorg-core-ts"           ->  from "@thorg/core"
from 'thorg-presentation'      ->  from '@thorg/presentation'
from "thorg-presentation"      ->  from "@thorg/presentation"
from 'thorg-vscode-shared-ts'  ->  from '@thorg/vscode-shared'
from "thorg-vscode-shared-ts"  ->  from "@thorg/vscode-shared"
from 'ThorgKotlinMP-thorgCoreShared'  ->  from '@thorg/kotlin-core-shared'
from 'ThorgKotlinMP-thorgCoreNodeJS'  ->  from '@thorg/kotlin-core-nodejs'
```

### Error Handling Strategy
- If any step fails compilation, revert that step and investigate
- Run tests frequently to catch issues early
- Keep commits atomic (one logical change per commit)

### Performance Considerations
- npm workspace symlinks are faster than webpack alias resolution
- TypeScript project references remain for incremental builds

### Backward Compatibility
- Once imports are updated, old names will no longer work
- This is intentional - the aliases/paths are being removed

---

## Testing Strategy

### Key Scenarios to Test
1. **Compilation**: `npm run compile` succeeds
2. **Unit Tests**: `npm run test_WithoutVSC_WithoutLoad` passes
3. **VSCode Tests**: `npm run test:vscode` passes (if server available)
4. **Storybook**: `npm run build-storybook` succeeds
5. **Extension Package**: `./build.sh` creates valid .vsix

### Integration Points Requiring Tests
- Import resolution from each library to its dependencies
- Webpack bundling of extension and webview
- TypeScript type checking across package boundaries

### Edge Cases to Consider
- Dynamic imports (if any exist)
- Re-exports in barrel files
- CSS module imports in presentation library

---

## Acceptance Criteria

### Automated Verification Commands

```bash
# 1. Clean install to verify workspace resolution
rm -rf node_modules
npm install

# 2. Full compilation
npm run compile

# 3. All tests (excluding load tests and VSCode-dependent tests)
npm run test_WithoutVSC_WithoutLoad

# 4. Storybook build
npm run build-storybook

# 5. Lint check (imports should still be valid)
npm run lint

# 6. VSCode extension package build
./build.sh
```

### Success Criteria
- All commands above complete without errors
- No remaining references to old package names in source files
- Only KotlinJS aliases remain in webpack/tsconfig (for non-npm packages)
- `vitest.*.config.mts` files have no TS library aliases

---

## Risks and Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Missed import statements | Low | Medium | Use automated find/replace with verification |
| Breaking circular dependency | Low | High | Test after each phase |
| Storybook hot reload breaks | Medium | Low | Keep src-pointing aliases for dev experience |
| Test discovery issues | Low | Medium | Verify each test suite independently |

---

## Open Questions / Decisions Needed

1. **thorg-test-tools-ts**: Should this also become a workspace package in the future? Currently it has no package.json and is not imported from other packages. **Recommendation**: Leave as-is for now, address in a future phase if needed.

2. **KotlinJS packages**: These packages exist in `kotlin-libs/` and are not standard npm packages. They must retain their aliases/paths. **Confirmed**: Keep KotlinJS resolution configuration.

3. **Storybook src aliases**: Should Storybook use dist or src for library resolution? **Recommendation**: Keep src for hot reloading during development.

---

## Execution Order Summary

1. **Phase 3.1**: Update all source file imports (largest change, do first)
2. **Phase 3.2**: Update TSConfig paths
3. **Phase 3.3**: Update Webpack aliases
4. **Phase 3.4**: Update Storybook config
5. **Phase 3.5**: Update Vitest configs
6. **Phase 3.6**: Update index.ts re-exports

**Estimated effort**: 2-4 hours for implementation and testing

**Commit strategy**: One commit per phase, or combine 3.2-3.6 into a single "update configuration" commit.

---
---

# REVISION v2 - Addressing Plan Review Feedback

## Revision Summary

This revision addresses two required changes from the PLAN_REVIEWER:

1. **Fix `thorg-core-shared-ts/tsconfig.json` analysis** - The original plan incorrectly stated this file only had KotlinJS path. It actually has `thorg-test-tools-ts` paths that must be preserved.

2. **Clarify KotlinJS path handling strategy** - Picking a consistent approach: **Keep tsconfig paths and update names to `@thorg/kotlin-*`**.

---

## Revised Section: Phase 3.2 - TSConfig Path Handling

### KotlinJS Path Strategy Decision

**Decision: Keep paths and update names to `@thorg/kotlin-*`**

**Rationale:**
- KotlinJS packages ARE in npm workspaces (verified in root `package.json`)
- They have valid `main` entries pointing to `.js` files
- However, TypeScript resolution still benefits from explicit paths because:
  - The `package.json` has no `types` field
  - The `.d.ts` files are co-located with `.js` files but not explicitly declared
  - Explicit paths provide deterministic resolution for IDE tooling
- Consistency: Update path names from `ThorgKotlinMP-*` to `@thorg/kotlin-*` to match the package names

### Corrected: `thorg-core-shared-ts/tsconfig.json` (Phase 3.2 Step 1)

**Original (Incorrect):**
> - Keep `ThorgKotlinMP-thorgCoreShared` path (maps to local kotlin-libs)
> - Update to new name: `@thorg/kotlin-core-shared`

**Corrected:**
The actual current content is:
```json
"paths": {
  "thorg-test-tools-ts": ["../thorg-test-tools-ts/dist/index"],
  "thorg-test-tools-ts/*": ["../thorg-test-tools-ts/dist/*"],
  "ThorgKotlinMP-thorgCoreShared": ["../kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared"]
}
```

**Required changes:**
1. **Keep** `thorg-test-tools-ts` paths (not a workspace package, not imported elsewhere, but needed for potential future use and type resolution)
2. **Update** `ThorgKotlinMP-thorgCoreShared` to `@thorg/kotlin-core-shared`

**Result:**
```json
"paths": {
  "thorg-test-tools-ts": ["../thorg-test-tools-ts/dist/index"],
  "thorg-test-tools-ts/*": ["../thorg-test-tools-ts/dist/*"],
  "@thorg/kotlin-core-shared": ["../kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared"]
}
```

---

### Corrected Phase 3.2 Full Steps

**1. `thorg-core-shared-ts/tsconfig.json`**
   - **Keep** `thorg-test-tools-ts` paths (unchanged)
   - **Update** `ThorgKotlinMP-thorgCoreShared` path to `@thorg/kotlin-core-shared`

**2. `thorg-vscode-shared-ts/tsconfig.json`**
   - Remove entire `paths` section (only had `thorg-core-shared-ts`)
   - Remove `baseUrl` if no longer needed

**3. `thorg-core-ts/tsconfig.json`**
   - Remove entire `paths` section (only had `thorg-core-shared-ts`)
   - Remove `baseUrl` if no longer needed

**4. `thorg-presentation/tsconfig.json`**
   - **Remove** `thorg-core-shared-ts` and `thorg-core-ts` paths
   - **Keep** `thorg-test-tools-ts` path (not a workspace package)

**5. `webview/tsconfig.json`**
   - **Remove** all TS library paths (`thorg-core-shared-ts`, `thorg-core-ts`, `thorg-presentation`, `thorg-vscode-shared-ts`)
   - **Update** `ThorgKotlinMP-thorgCoreShared` path to `@thorg/kotlin-core-shared`

**6. `tsconfig.json` (root)**
   - **Remove** all TS library paths (`thorg-core-ts`, `thorg-core-shared-ts`, `thorg-presentation`, `thorg-vscode-shared-ts`, `thorg-test-tools-ts`)
   - **Update** `ThorgKotlinMP-thorgCoreNodeJS` path to `@thorg/kotlin-core-nodejs`

---

## Optional Improvements Incorporated

### 1. Pre-flight Workspace Verification (Add to Phase 3.1)

Before starting any changes, verify npm workspaces are correctly configured:

```bash
# Verify workspace symlinks exist
ls -la node_modules/@thorg/

# Verify packages resolve
node -e "console.log(require.resolve('@thorg/core-shared'))"
node -e "console.log(require.resolve('@thorg/core'))"
node -e "console.log(require.resolve('@thorg/presentation'))"
node -e "console.log(require.resolve('@thorg/vscode-shared'))"
node -e "console.log(require.resolve('@thorg/kotlin-core-shared'))"
node -e "console.log(require.resolve('@thorg/kotlin-core-nodejs'))"
```

If any of these fail, run `npm install` first.

### 2. Merge Phase 3.6 into Phase 3.1

Phase 3.6 (update `src/index.ts` re-exports) is merged into Phase 3.1 Step 5 since it's logically part of updating import statements in source files.

**Updated Phase 3.1 Step 5:**
> 5. Update imports in `src/` files (main VSCode extension)
>    - Replace `thorg-core-shared-ts` with `@thorg/core-shared`
>    - Replace `thorg-core-ts` with `@thorg/core`
>    - Replace `thorg-presentation` with `@thorg/presentation`
>    - Replace `thorg-vscode-shared-ts` with `@thorg/vscode-shared`
>    - Replace `ThorgKotlinMP-thorgCoreNodeJS` with `@thorg/kotlin-core-nodejs`
>    - **Update re-export in `src/index.ts`** from `thorg-core-ts` to `@thorg/core`

### 3. Dynamic Import Verification

Add verification step to Phase 3.1:

```bash
# Check for dynamic imports that may need manual attention
grep -r "import(" --include="*.ts" ./src ./thorg-* | grep -v node_modules
```

Review any results for package name references that need updating.

---

## Revised Execution Order

1. **Phase 3.0** (NEW): Pre-flight verification of npm workspaces
2. **Phase 3.1**: Update all source file imports (includes former Phase 3.6)
3. **Phase 3.2**: Update TSConfig paths (corrected)
4. **Phase 3.3**: Update Webpack aliases
5. **Phase 3.4**: Update Storybook config
6. **Phase 3.5**: Update Vitest configs

---

## Key Clarifications

| Question | Answer |
|----------|--------|
| Keep or remove KotlinJS tsconfig paths? | **Keep and update names** to `@thorg/kotlin-*` |
| Keep or remove `thorg-test-tools-ts` paths? | **Keep** (not a workspace package) |
| What about `thorg-test-tools-ts` in root tsconfig? | **Remove** (root should only have KotlinJS paths) |
| Storybook src aliases? | **Keep pointing to src** for hot reload, but update alias names |

---

PLAN_STATUS: READY_FOR_IMPLEMENTATION
