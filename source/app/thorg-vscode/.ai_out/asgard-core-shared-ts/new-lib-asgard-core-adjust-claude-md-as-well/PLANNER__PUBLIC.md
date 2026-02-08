# Implementation Plan: Add `asgard-core-shared-ts` Library

## 1. Problem Understanding

### Goal
Add a new shared TypeScript library `asgard-core-shared-ts` to the thorg-vscode monorepo that:
- Is browser-safe (no Node.js dependencies)
- Becomes a dependency of `thorg-core-shared-ts`
- Follows existing monorepo patterns

### Key Constraints
- Must follow the established npm workspace pattern
- Must be browser-safe (no Node.js APIs)
- Must maintain the architectural principle: "asgard must NOT depend on thorg"
- Must integrate seamlessly with existing build/test infrastructure

### Assumptions
- The library will initially be empty (placeholder export) to validate integration
- Code from `thorg-core-shared-ts/src/asgard/` may eventually migrate here (but NOT part of this task)

---

## 2. High-Level Architecture

### Package Dependency Graph (Updated)

```
                    ┌──────────────────────────┐
                    │ @thorg/kotlin-core-shared│
                    └────────────┬─────────────┘
                                 │
                                 │
              ┌──────────────────┼──────────────────┐
              │                  │                  │
              ▼                  │                  ▼
    ┌─────────────────┐          │        ┌─────────────────┐
    │@asgard/core-    │          │        │@thorg/kotlin-   │
    │shared  [NEW]    │          │        │core-nodejs      │
    └────────┬────────┘          │        └────────┬────────┘
             │                   │                 │
             ▼                   │                 │
    ┌─────────────────┐          │                 │
    │@thorg/core-     │◄─────────┘                 │
    │shared           │                            │
    └────────┬────────┘                            │
             │                                     │
             └────────────────────┬────────────────┘
                                  │
              ┌───────────────────┼───────────────────┐
              │                   │                   │
              ▼                   ▼                   ▼
    ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
    │@thorg/          │  │  @thorg/core    │  │@thorg/vscode-   │
    │presentation     │  │  (Node.js)      │  │shared           │
    └─────────────────┘  └─────────────────┘  └─────────────────┘
```

### #QUESTION_FOR_HUMAN: Package Naming Decision

Two options for the package name:

| Option | Package Name | Scope | Rationale |
|--------|--------------|-------|-----------|
| **A** | `@asgard/core-shared` | New `@asgard` scope | Clean separation; "asgard" is a foundational layer that thorg builds upon. Follows the constraint that asgard must NOT depend on thorg. |
| **B** | `@thorg/asgard-core-shared` | Existing `@thorg` scope | Keeps all packages under single scope; simpler workspace management. |

**Recommendation:** Option A (`@asgard/core-shared`) - creates clear architectural boundary.

**Please confirm which option to use before implementation.**

---

## 3. Implementation Phases

### Phase 1: Create New Library Directory and Files

**Goal:** Create the `asgard-core-shared-ts` library with minimal structure.

**Components Affected:** New directory `asgard-core-shared-ts/`

**Key Steps:**

1. Create directory structure:
   ```
   asgard-core-shared-ts/
   ├── package.json
   ├── tsconfig.json
   ├── vitest.unittest.config.mts
   ├── vitest.integtest.config.mts
   └── src/
       └── index.ts
   ```

2. Create `package.json`:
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
     },
     "scripts": {
       "clean": "rimraf dist tsconfig.tsbuildinfo",
       "compile": "tsc -p .",
       "watch": "tsc -p . --watch",
       "test": "vitest run --config vitest.unittest.config.mts"
     }
   }
   ```

3. Create `tsconfig.json`:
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

4. Create `src/index.ts`:
   ```typescript
   /**
    * Asgard Core Shared Library
    *
    * Browser-safe foundational utilities that can be used by both
    * browser and Node.js contexts.
    *
    * This library sits below @thorg/core-shared in the dependency hierarchy.
    */

   // Placeholder export to validate library integration
   export const ASGARD_CORE_SHARED_VERSION = '0.0.1';
   ```

5. Create `vitest.unittest.config.mts`:
   ```typescript
   import { defineConfig } from 'vitest/config';

   export default defineConfig({
     test: {
       include: ['asgard-core-shared-ts/src/**/*.test.ts'],
       environment: 'node',
       coverage: {
         provider: 'v8',
         reporter: ['text', 'html'],
         include: ['asgard-core-shared-ts/src/**/*.ts'],
         exclude: [
           'asgard-core-shared-ts/src/**/*.test.ts',
           'asgard-core-shared-ts/src/**/*.integtest.ts',
           'asgard-core-shared-ts/src/**/*.d.ts',
         ],
       },
     },
     root: process.cwd(),
   });
   ```

6. Create `vitest.integtest.config.mts`:
   ```typescript
   import { defineConfig } from 'vitest/config';

   export default defineConfig({
     test: {
       include: ['asgard-core-shared-ts/src/**/*.integtest.ts'],
       environment: 'node',
     },
     root: process.cwd(),
   });
   ```

**Dependencies:** None

**Verification:**
- Directory structure matches specification
- Files have correct content

---

### Phase 2: Update Root Configuration

**Goal:** Register the new library as a workspace package.

**Components Affected:**
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/package.json`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/tsconfig.json`

**Key Steps:**

1. Update root `package.json` workspaces array:
   ```json
   "workspaces": [
     "asgard-core-shared-ts",  // ADD THIS - alphabetically first
     "thorg-core-shared-ts",
     "thorg-core-ts",
     "thorg-presentation",
     "thorg-vscode-shared-ts",
     "kotlin-libs/thorgCoreShared",
     "kotlin-libs/thorgCoreNodeJS"
   ]
   ```

2. Update root `package.json` dependencies (add to dependencies section):
   ```json
   "@asgard/core-shared": "workspace:*"
   ```

3. Update root `tsconfig.json` references array (add before thorg-core-shared-ts):
   ```json
   "references": [
     { "path": "./asgard-core-shared-ts" },  // ADD THIS
     { "path": "./thorg-core-ts" },
     { "path": "./thorg-core-shared-ts" },
     { "path": "./thorg-presentation" },
     { "path": "./thorg-vscode-shared-ts" },
     { "path": "./thorg-test-tools-ts" }
   ]
   ```

4. Update root `tsconfig.json` exclude array:
   ```json
   "exclude": [
     "node_modules",
     "dist",
     "asgard-core-shared-ts",  // ADD THIS
     "thorg-core-ts",
     "thorg-core-shared-ts",
     "thorg-presentation",
     "thorg-vscode-shared-ts",
     "thorg-test-tools-ts",
     "webview/**/*",
     "src/StructuredTestReporter.test.ts"
   ]
   ```

**Dependencies:** Phase 1 complete

**Verification:**
- `npm install` succeeds without errors
- Symlink created at `node_modules/@asgard/core-shared`

---

### Phase 3: Configure `thorg-core-shared-ts` to Depend on New Library

**Goal:** Add `asgard-core-shared-ts` as a dependency of `thorg-core-shared-ts`.

**Components Affected:**
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-shared-ts/package.json`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-shared-ts/tsconfig.json`

**Key Steps:**

1. Update `thorg-core-shared-ts/package.json` dependencies:
   ```json
   "dependencies": {
     "@asgard/core-shared": "*",  // ADD THIS
     "@thorg/kotlin-core-shared": "*"
   }
   ```

2. Update `thorg-core-shared-ts/tsconfig.json` references:
   ```json
   "references": [
     { "path": "../asgard-core-shared-ts" },  // ADD THIS
     { "path": "../thorg-test-tools-ts" }
   ]
   ```

**Dependencies:** Phase 2 complete

**Verification:**
- `npm install` succeeds
- `thorg-core-shared-ts` can import from `@asgard/core-shared`

---

### Phase 4: Add Build Scripts for New Library

**Goal:** Integrate the new library into the build pipeline.

**Components Affected:**
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/package.json` (scripts section)

**Key Steps:**

1. Add compile script to root `package.json` scripts:
   ```json
   "compile:asgard-core-shared": "tsc --build asgard-core-shared-ts"
   ```

2. Update `compile` script to include new library (must compile BEFORE core-shared):
   ```json
   "compile": "npm run compile:asgard-core-shared && npm run compile:core-shared && npm run compile:core && npm run compile:vscode-shared && npm run compile:presentation && npm run compile:test-tools && npm run compile:webview && webpack && echo '✅ - Compiled successfully'"
   ```

3. Add test scripts to root `package.json`:
   ```json
   "unittest:asgard-core-shared": "vitest run -c asgard-core-shared-ts/vitest.unittest.config.mts",
   "unittest:asgard-core-shared:watch": "vitest watch -c asgard-core-shared-ts/vitest.unittest.config.mts",
   "integtest:asgard-core-shared": "vitest run -c asgard-core-shared-ts/vitest.integtest.config.mts",
   "test:asgard-core-shared": "npm run unittest:asgard-core-shared && npm run integtest:asgard-core-shared"
   ```

4. Update `test_WithoutVSC_WithoutLoad` script to include new library tests:
   ```json
   "test_WithoutVSC_WithoutLoad": "npm run unittest:asgard-core-shared && npm run unittest:core && npm run unittest:core-shared && npm run unittest:vscode-shared && npm run unittest:presentation && npm run integtest:asgard-core-shared && npm run integtest:core && npm run integtest:core-shared && npm run integtest:vscode-shared && npm run integtest:presentation && npm run test:vscode:unit && npm run test:vscode:integ"
   ```

**Dependencies:** Phase 3 complete

**Verification:**
- `npm run compile:asgard-core-shared` succeeds
- `npm run test:asgard-core-shared` succeeds (empty test suite is OK)

---

### Phase 5: Update CLAUDE.md Documentation

**Goal:** Document the new library in the project's AI assistant instructions.

**Components Affected:**
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/ai_input/memory/auto_load/0_project_overview.md`

**Key Steps:**

1. Update `ai_input/memory/auto_load/0_project_overview.md` to include the new library:

   Add to the architecture description (between thorg-core-shared-ts and the note about thorg server):
   ```markdown
   - **asgard-core-shared-ts** - Foundational browser-safe TypeScript library.
       - This is the lowest-level TS library in the dependency hierarchy.
       - Contains core utilities that both asgard and thorg layers can depend on.
       - Must NOT depend on any thorg packages.
   ```

   Update the thorg-core-shared-ts description:
   ```markdown
   - **thorg-core-shared-ts** - Core TypeScript library that does **NOT** depend on NodeJS Libraries.
       - This is used by both `thorg-core-ts` and `thorg-presentation`.
       - depends-on-directly:
           - `asgard-core-shared-ts`
   ```

2. Regenerate CLAUDE.md by running:
   ```bash
   ./CLAUDE.generate.sh
   ```

   Or the equivalent command referenced in the CLAUDE.md instructions (likely `claude_md.generate.all_thorg`).

**Dependencies:** Phase 4 complete

**Verification:**
- CLAUDE.md contains updated library information
- Documentation accurately reflects new dependency graph

---

### Phase 6: Validate Integration

**Goal:** Verify the entire integration works end-to-end.

**Key Steps:**

1. Run `npm install` - should succeed with new workspace registered
2. Run `./compile.sh` - should compile all libraries including new one
3. Run `npm run test` - all tests should pass
4. Verify import works by temporarily adding to `thorg-core-shared-ts/src/index.ts`:
   ```typescript
   // Temporary verification - remove after confirming integration
   import { ASGARD_CORE_SHARED_VERSION } from '@asgard/core-shared';
   console.log('Asgard version:', ASGARD_CORE_SHARED_VERSION);
   ```
   Then remove this verification code.

**Dependencies:** Phase 5 complete

**Verification (Acceptance Criteria):**
- [ ] `npm install` succeeds without errors
- [ ] `./compile.sh` completes successfully
- [ ] `npm run test` passes (all existing tests still work)
- [ ] New library is importable from `thorg-core-shared-ts`
- [ ] Symlink exists at `node_modules/@asgard/core-shared`

---

## 4. Technical Considerations

### Browser Safety
The new library MUST NOT import:
- `fs`, `path`, `os`, `child_process`, or any Node.js built-in modules
- Any npm packages that depend on Node.js APIs

Consider adding ESLint rules to enforce this (similar pattern may exist for `thorg-core-shared-ts`).

### Build Order
The compile order is critical. The dependency chain is:
```
asgard-core-shared-ts → thorg-core-shared-ts → thorg-core-ts → ...
```

The root `compile` script must compile `asgard-core-shared-ts` BEFORE `thorg-core-shared-ts`.

### Version Consistency
All workspace packages use version `0.0.1` with `private: true`. The new library follows this pattern.

---

## 5. Testing Strategy

### Immediate Tests
- Library compilation succeeds
- Empty test suite runs without errors
- Integration with `thorg-core-shared-ts` works

### Future Considerations
When code is moved into this library:
- Unit tests for each utility function
- Integration tests for cross-module interactions
- Browser compatibility tests (jsdom environment)

---

## 6. Open Questions / Decisions Needed

### #QUESTION_FOR_HUMAN: Package Scope (Critical)

As noted in Section 2, please confirm:
- **Option A:** `@asgard/core-shared` (recommended)
- **Option B:** `@thorg/asgard-core-shared`

### Future Migration

Is there an intent to migrate existing code from `thorg-core-shared-ts/src/asgard/` to this new library? If so:
- This should be a separate task
- Will require careful dependency analysis
- May affect multiple consumers

---

## 7. File Checklist

### New Files to Create

| File | Description |
|------|-------------|
| `asgard-core-shared-ts/package.json` | Package manifest |
| `asgard-core-shared-ts/tsconfig.json` | TypeScript configuration |
| `asgard-core-shared-ts/vitest.unittest.config.mts` | Unit test configuration |
| `asgard-core-shared-ts/vitest.integtest.config.mts` | Integration test configuration |
| `asgard-core-shared-ts/src/index.ts` | Library entry point |

### Existing Files to Modify

| File | Changes |
|------|---------|
| `package.json` (root) | Add to workspaces, dependencies, scripts |
| `tsconfig.json` (root) | Add to references, exclude |
| `thorg-core-shared-ts/package.json` | Add dependency |
| `thorg-core-shared-ts/tsconfig.json` | Add reference |
| `ai_input/memory/auto_load/0_project_overview.md` | Document new library |

---

## 8. Rollback Plan

If issues arise:

1. Remove `asgard-core-shared-ts/` directory
2. Revert changes to `package.json` (root and thorg-core-shared-ts)
3. Revert changes to `tsconfig.json` (root and thorg-core-shared-ts)
4. Run `npm install` to restore previous state
5. Regenerate CLAUDE.md

---

## Summary

This plan adds `asgard-core-shared-ts` as a new workspace library following existing patterns. The implementation is straightforward with 6 phases, primarily configuration changes. The main decision point is the package scope naming convention.

**Estimated Effort:** 30-60 minutes for implementation, assuming the naming decision is made.
