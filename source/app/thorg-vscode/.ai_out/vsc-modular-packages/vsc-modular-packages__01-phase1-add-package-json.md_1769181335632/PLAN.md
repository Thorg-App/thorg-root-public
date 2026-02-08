# Implementation Plan: Phase 1 - Add package.json to Each Library

## Problem Understanding

### Goal
Add minimal `package.json` files to 4 TypeScript libraries to prepare them for npm workspaces. This is a preparatory step that does NOT yet enable workspace mode.

### Constraints
- Do NOT add dependencies yet (Phase 4)
- Existing tsconfig path aliases MUST continue working
- Must compile and pass tests after changes

### Assumptions
- Libraries already have `dist/` output directories from TypeScript compilation
- Each library already has a `tsconfig.json` (verified)
- Path aliases in root `tsconfig.json` resolve to `<library>/dist/index`

---

## Current State

| Library | Has package.json | Current State |
|---------|------------------|---------------|
| `thorg-core-shared-ts` | No | Needs creation |
| `thorg-core-ts` | No | Needs creation |
| `thorg-presentation` | No | Needs creation |
| `thorg-vscode-shared-ts` | Yes | Needs update |

### thorg-vscode-shared-ts/package.json (Existing)
```json
{
  "name": "thorg-vscode-shared-ts",
  "version": "0.0.1",
  "description": "Shared VSCode messaging infrastructure for Thorg",
  "main": "dist/index.js",
  "types": "dist/index.d.ts",
  "scripts": {
    "clean": "rimraf dist tsconfig.tsbuildinfo",
    "compile": "tsc -p .",
    "watch": "tsc -p . --watch",
    "test": "vitest run --config vitest.unittest.config.mts"
  }
}
```

**Changes needed:**
- Rename: `thorg-vscode-shared-ts` -> `@thorg/vscode-shared`
- Add: `"private": true`
- Add: `exports` field
- Update: `main` and `types` paths to include `./` prefix

---

## Implementation Phases

### Phase 1.1: Create package.json for thorg-core-shared-ts

**Goal:** Add minimal package.json to the browser-safe core shared library.

**File:** `thorg-core-shared-ts/package.json`

**Content:**
```json
{
  "name": "@thorg/core-shared",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

**Verification:** File exists at correct path.

---

### Phase 1.2: Create package.json for thorg-core-ts

**Goal:** Add minimal package.json to the Node.js core library.

**File:** `thorg-core-ts/package.json`

**Content:**
```json
{
  "name": "@thorg/core",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

**Verification:** File exists at correct path.

---

### Phase 1.3: Create package.json for thorg-presentation

**Goal:** Add minimal package.json to the presentation layer library.

**File:** `thorg-presentation/package.json`

**Content:**
```json
{
  "name": "@thorg/presentation",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

**Verification:** File exists at correct path.

---

### Phase 1.4: Update package.json for thorg-vscode-shared-ts

**Goal:** Update existing package.json to align with workspace naming and structure.

**File:** `thorg-vscode-shared-ts/package.json`

**New Content (replacing entire file):**
```json
{
  "name": "@thorg/vscode-shared",
  "version": "0.0.1",
  "private": true,
  "description": "Shared VSCode messaging infrastructure for Thorg",
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  },
  "scripts": {
    "clean": "rimraf dist tsconfig.tsbuildinfo",
    "compile": "tsc -p .",
    "watch": "tsc -p . --watch",
    "test": "vitest run --config vitest.unittest.config.mts"
  }
}
```

**Changes from existing:**
- `name`: `thorg-vscode-shared-ts` -> `@thorg/vscode-shared`
- Added: `"private": true`
- Added: `exports` field
- Updated: `main` and `types` with `./` prefix for consistency

**Preserved:**
- `description` (useful documentation)
- `scripts` (existing useful scripts)

> **DEVIATION_EXPLANATION:** The task specification template shows a minimal package.json without scripts for this file. However, this plan intentionally preserves the existing `clean`, `compile`, `watch`, and `test` scripts. Rationale: (1) These scripts are functional and currently used by developers, (2) Removing them would break existing workflows, (3) The task goal is to add workspace metadata, not to remove useful tooling. This is a safe improvement over the task template.

---

### Phase 1.5: Verification

**Goal:** Ensure changes don't break existing compilation and tests.

**Commands to run (in order):**

1. **Compile check:**
   ```bash
   ./compile.sh
   ```
   Expected: Exits with 0, no errors.

2. **Test check:**
   ```bash
   npm run test
   ```
   Expected: All tests pass.

---

## File Summary

| Target File | Action | New Name |
|-------------|--------|----------|
| `thorg-core-shared-ts/package.json` | CREATE | `@thorg/core-shared` |
| `thorg-core-ts/package.json` | CREATE | `@thorg/core` |
| `thorg-presentation/package.json` | CREATE | `@thorg/presentation` |
| `thorg-vscode-shared-ts/package.json` | UPDATE | `@thorg/vscode-shared` |

---

## Risk Assessment

### Low Risk
- These changes only add metadata files; no code changes.
- Path aliases in root tsconfig.json continue to work unchanged.
- No dependencies are modified.

### Potential Issues
1. **Scripts in thorg-vscode-shared-ts:** Preserved to avoid breaking existing workflows.
2. **Package name collision:** Using `@thorg/` scope ensures uniqueness.

### Rollback Plan
Delete the 3 new package.json files and revert thorg-vscode-shared-ts/package.json to original.

---

## Acceptance Criteria Checklist

- [ ] `thorg-core-shared-ts/package.json` exists with `@thorg/core-shared`
- [ ] `thorg-core-ts/package.json` exists with `@thorg/core`
- [ ] `thorg-presentation/package.json` exists with `@thorg/presentation`
- [ ] `thorg-vscode-shared-ts/package.json` updated to `@thorg/vscode-shared`
- [ ] All package.json files have `"private": true`
- [ ] All use `@thorg/` scoped naming
- [ ] `./compile.sh` succeeds
- [ ] `npm run test` passes
