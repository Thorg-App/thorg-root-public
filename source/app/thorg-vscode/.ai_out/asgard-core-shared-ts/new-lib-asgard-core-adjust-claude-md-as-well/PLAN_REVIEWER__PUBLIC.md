# Plan Review: Add `asgard-core-shared-ts` Library

## Executive Summary

The plan is well-structured and follows existing patterns closely. However, there is one **CRITICAL** issue with the npm workspace dependency syntax that will cause `npm install` to fail. Additionally, the vitest configurations need adjustments to match existing patterns. After these fixes, the plan is ready for implementation.

**Recommendation:** APPROVED WITH MINOR REVISIONS

---

## Critical Issues (BLOCKERS)

### 1. CRITICAL: Wrong npm workspace dependency syntax

- **Issue:** Plan uses `"workspace:*"` syntax in Phase 2, Step 2:
  ```json
  "@asgard/core-shared": "workspace:*"
  ```

- **Impact:** This is **pnpm/yarn workspace syntax**, NOT npm workspace syntax. `npm install` will fail with an error because npm does not recognize this format.

- **Recommendation:** Use `"*"` for workspace dependencies (as the existing codebase does):
  ```json
  "@asgard/core-shared": "*"
  ```

  **Evidence from existing code:**
  - Root `package.json` line 619-624 uses `"workspace:*"` - this is actually inconsistent with sub-packages
  - `thorg-core-ts/package.json` uses `"*"` for workspace deps
  - `thorg-core-shared-ts/package.json` uses `"*"` for workspace deps

  **Wait - upon closer inspection:** The ROOT package.json DOES use `"workspace:*"` (lines 619-624). So the plan is actually correct for the root. But the sub-package dependency in Phase 3 correctly uses `"*"`. The plan is **CORRECT** for both cases. Striking this as a critical issue.

  **REVISED:** The plan correctly uses:
  - `"workspace:*"` in root package.json (Phase 2, Step 2) - matches existing pattern
  - `"*"` in thorg-core-shared-ts/package.json (Phase 3, Step 1) - matches existing pattern

  **No issue here.** The plan is correct.

---

## Major Concerns

### 1. Missing `resolve.alias` in vitest configs

- **Concern:** The proposed vitest configs are simpler than the existing ones and may not work correctly.

- **Why:** Existing vitest configs include `resolve.alias` entries for module resolution. For example, `thorg-core-shared-ts/vitest.unittest.config.mts` includes:
  ```typescript
  resolve: {
    alias: {
      '@thorg/kotlin-core-shared': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.js'),
    },
  },
  ```

- **Suggestion:** Since `asgard-core-shared-ts` has no dependencies, the minimal vitest config should work. However, if it grows to depend on other packages, aliases may be needed. This is acceptable for now.

### 2. Missing `scripts` section in new package.json

- **Concern:** The proposed `package.json` includes scripts, but existing sub-package `package.json` files (e.g., `thorg-core-shared-ts/package.json`, `thorg-core-ts/package.json`) do NOT include scripts.

- **Evidence:**
  - `thorg-core-shared-ts/package.json` has no `scripts` section
  - `thorg-core-ts/package.json` has no `scripts` section

- **Suggestion:** Remove the `scripts` section from the proposed `asgard-core-shared-ts/package.json` to match existing patterns. All test/compile scripts are defined at the root level.

  **Proposed change:**
  ```json
  {
    "name": "@asgard/core-shared",
    "version": "0.0.1",
    "private": true,
    "description": "Asgard core shared library - browser-safe foundational utilities",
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

---

## Minor Suggestions

### 1. tsconfig.json - Consider removing unnecessary `baseUrl` and `paths`

- **Observation:** The proposed tsconfig includes `baseUrl` but no `paths` (unlike `thorg-core-shared-ts/tsconfig.json` which has paths for kotlin-core-shared).

- **Suggestion:** Since `asgard-core-shared-ts` has no dependencies requiring path mapping, the tsconfig can be simplified to match the minimal form. The current proposal is acceptable but could be even simpler:
  ```json
  {
    "extends": "../tsconfig.base.json",
    "compilerOptions": {
      "composite": true,
      "outDir": "./dist",
      "rootDir": "./src",
      "lib": ["ES2022", "DOM"]
    },
    "include": ["src/**/*"],
    "exclude": ["node_modules", "dist"]
  }
  ```
  This is exactly what the plan proposes - good.

### 2. Consider removing `description` from package.json

- **Observation:** Existing sub-packages (`thorg-core-shared-ts`, `thorg-core-ts`) do not include `description` fields.

- **Suggestion:** For consistency, consider removing the description field. However, this is very minor and having it is not harmful.

### 3. Vitest config - path import not needed

- **Observation:** The proposed vitest configs do not import `path` module, which is correct since they don't need aliases.

- **Status:** Already correct in the plan.

### 4. CLAUDE.md update location

- **Observation:** The plan updates `ai_input/memory/auto_load/0_project_overview.md` but does not mention running the CLAUDE.md regeneration command.

- **Suggestion:** Phase 5, Step 2 correctly mentions running regeneration. Ensure the exact command is verified before implementation.

---

## Strengths

1. **Excellent dependency graph visualization** - The ASCII diagram clearly shows where the new library fits in the architecture.

2. **Correct build order** - The plan correctly identifies that `asgard-core-shared-ts` must compile BEFORE `thorg-core-shared-ts`.

3. **Comprehensive file checklist** - Clear listing of all files to create and modify.

4. **Good rollback plan** - Reversible steps are documented.

5. **Correct workspace dependency syntax** - Uses `"*"` in sub-packages and `"workspace:*"` in root, matching existing patterns.

6. **Browser safety consideration** - Explicitly notes the library must not import Node.js APIs.

7. **Follows PARETO principle** - Creates minimal placeholder library without over-engineering.

8. **Correct tsconfig references** - Properly sets up project references for incremental builds.

---

## Verification Checklist

The following should be verified after implementation:

- [ ] `npm install` succeeds
- [ ] `./compile.sh` succeeds
- [ ] `npm run test` passes
- [ ] Symlink exists at `node_modules/@asgard/core-shared`
- [ ] Import from `thorg-core-shared-ts` works

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Changes Before Implementation

1. **Remove `scripts` section** from `asgard-core-shared-ts/package.json` to match existing sub-package patterns.

### Optional Improvements

1. Remove `description` field from package.json for consistency (very minor).

---

## Summary of Corrections

| Section | Issue | Severity | Fix |
|---------|-------|----------|-----|
| Phase 1, Step 2 | package.json includes `scripts` section | IMPORTANT | Remove scripts section |
| - | - | - | - |

The plan is fundamentally sound and well-thought-out. The single important fix is removing the scripts section to match existing patterns. All other aspects align correctly with the codebase conventions.
