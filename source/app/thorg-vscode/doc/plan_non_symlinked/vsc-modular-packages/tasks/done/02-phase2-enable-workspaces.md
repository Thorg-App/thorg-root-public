# Task 02: Phase 2 - Enable npm Workspaces

**Status:** DONE
**Phase:** Phase 2
**Depends On:** Task 00 (Gradle KotlinJS), Task 01 (Add package.json)
**High-Level Reference:** [vsc-modular-packages-high-level.md](../../vsc-modular-packages-high-level.md#phase-2-enable-workspaces-in-root)

## Goal

Enable npm workspaces in the root `package.json` and create symlinks for all workspace packages.

## Prerequisites

- npm v7+ required (verify with `npm --version`)
- Task 00 complete (KotlinJS scoped package names)
- Task 01 complete (package.json files exist)

## Requirements

### 1. Update Root package.json

Add workspaces configuration and workspace dependencies:

```json
{
  "workspaces": [
    "thorg-core-shared-ts",
    "thorg-core-ts",
    "thorg-presentation",
    "thorg-vscode-shared-ts",
    "kotlin-libs/thorgCoreShared",
    "kotlin-libs/thorgCoreNodeJS"
  ],
  "dependencies": {
    "@thorg/core": "workspace:*",
    "@thorg/core-shared": "workspace:*",
    "@thorg/presentation": "workspace:*",
    "@thorg/vscode-shared": "workspace:*",
    "@thorg/kotlin-core-shared": "workspace:*",
    "@thorg/kotlin-core-nodejs": "workspace:*"
  }
}
```

### 2. Run npm install

```bash
npm install
```

This creates symlinks in `node_modules`:
```
node_modules/@thorg/core-shared  →  ../thorg-core-shared-ts
node_modules/@thorg/core         →  ../thorg-core-ts
node_modules/@thorg/presentation →  ../thorg-presentation
node_modules/@thorg/vscode-shared → ../thorg-vscode-shared-ts
node_modules/@thorg/kotlin-core-shared → ../kotlin-libs/thorgCoreShared
node_modules/@thorg/kotlin-core-nodejs → ../kotlin-libs/thorgCoreNodeJS
```

### 3. Validation

Both old (path alias) and new (workspace) resolution should work after this phase.

## Acceptance Criteria

- [x] `npm install` succeeds without errors
- [x] Symlinks exist in `node_modules/@thorg/` for all 6 packages
- [x] `./compile.sh` succeeds
- [x] `npm run test` passes (852/853, 1 pre-existing SSE test failure unrelated to this task)
- [x] Sanity check passes (see validation procedure below)

## Validation Procedure

Verify that failing tests are properly caught:

```bash
# 1. Add a temporary failing test
echo 'import { describe, it, expect } from "vitest";
describe("sanity", () => {
  it("should fail", () => { expect(true).toBe(false); });
});' > thorg-core-shared-ts/src/sanity.test.ts

# 2. Run tests - MUST fail
npm run unittest:core-shared
# Expected: Test failure reported

# 3. Clean up
rm thorg-core-shared-ts/src/sanity.test.ts
```

Repeat sanity check for each workspace package:
- `thorg-core-shared-ts`
- `thorg-core-ts`
- `thorg-presentation`
- `thorg-vscode-shared-ts`

## Files to Modify

- `package.json` (root)

## Notes

- After this phase, imports can use either old names (`thorg-core-shared-ts`) or new names (`@thorg/core-shared`)
- Do NOT remove old tsconfig paths yet - that happens in Phase 3
- The workspace protocol `workspace:*` tells npm to resolve locally
