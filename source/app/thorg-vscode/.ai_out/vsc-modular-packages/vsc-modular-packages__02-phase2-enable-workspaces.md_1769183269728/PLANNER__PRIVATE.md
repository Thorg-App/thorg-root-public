# PLANNER Private Notes: Phase 2 - Enable npm Workspaces

## Analysis Summary

### Prerequisites Verified
- npm v10.8.2 installed (>= v7 required for workspace protocol)
- All 6 library package.json files exist with correct @thorg/ scoped names:
  - `@thorg/core-shared` (thorg-core-shared-ts)
  - `@thorg/core` (thorg-core-ts)
  - `@thorg/presentation` (thorg-presentation)
  - `@thorg/vscode-shared` (thorg-vscode-shared-ts)
  - `@thorg/kotlin-core-shared` (kotlin-libs/thorgCoreShared)
  - `@thorg/kotlin-core-nodejs` (kotlin-libs/thorgCoreNodeJS)
- All have `"private": true`
- No @thorg directory currently exists in node_modules (expected)

### Task Complexity Assessment: LOW

This is a straightforward task:
1. Add two JSON fields to root package.json
2. Run npm install
3. Verify symlinks and tests

### Potential Issues Considered

1. **package-lock.json regeneration**: npm install will regenerate the lock file with workspace references. This is expected and correct.

2. **Dependencies vs devDependencies**: The task spec puts @thorg packages in `dependencies`. This is intentional because:
   - The root package.json represents the VSCode extension
   - The extension uses these libraries at runtime
   - Putting them in devDependencies could cause issues with vsce packaging

3. **Hoisting behavior**: npm workspaces hoist shared dependencies to root node_modules. This should be fine since we're not adding package-level dependencies yet (that's Phase 4).

4. **Sanity check scope**: Task says to check 4 libraries (excluding kotlin-libs). This makes sense because kotlin-libs don't have vitest configs - they are built by Gradle.

### Decisions Made

1. **Follow task spec exactly**: No deviations needed. The task is well-specified.

2. **JSON field ordering**: Add `workspaces` near the top (after standard fields like name, version) and `dependencies` in its conventional location (already exists for external deps).

3. **Preserve existing dependencies**: The root package.json already has external dependencies (axios, react, etc.). We ADD the @thorg/* entries to the existing dependencies object.

4. **Sanity check order**: Test libraries in dependency order (core-shared first, then core, etc.) though for Phase 2 it doesn't strictly matter since we're not adding inter-package deps yet.

### Validation Strategy

1. **npm install**: Must complete without errors
2. **Symlink verification**: Check that all 6 symlinks exist in node_modules/@thorg/
3. **compile.sh**: Must succeed (typescript compilation)
4. **npm run test**: Must pass (comprehensive test suite)
5. **Sanity check**: Add failing test to each TS library, verify failure, remove

### Risk Assessment: VERY LOW

- Changes are additive (new fields only)
- No breaking changes to existing functionality
- Easy to rollback (remove fields, npm install)
- Both old (tsconfig paths) and new (workspace) resolution work in parallel
