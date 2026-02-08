# Phase 2: Library Infrastructure & Build Integration

## Problem Understanding

### Goal
Set up the `thorg-react-flow` library infrastructure at `libs/ui/thorg-react-flow/` with all necessary configuration files, directory structure, and build integration.

### Constraints
- Must follow existing patterns from `thorg-wysiwyg-editor-ts` and `thorg-react-primitives`
- Library is browser-only (no Node.js sync methods)
- Must integrate with root `build.gradle.kts` for npm install and IDEA configuration
- Uses Vite for build tooling (not tsc-based like core-shared libraries)

### Assumptions
- Library will be used by `thorg-presentation` (not part of npm workspaces, similar to wysiwyg-editor)
- React 19.2.0 (matching other UI libraries)
- @xyflow/react ^12.0.0 and @dagrejs/dagre ^1.0.0 as specified

---

## High-Level Architecture

```
libs/ui/thorg-react-flow/
  src/
    index.ts                    # Barrel export (stub for Phase 2)
    test/
      setup.ts                  # Vitest setup for React Testing Library
    components/
      ReactFlowContainer/       # (created in Phase 3)
      EdgePatterns/             # (created in Phase 3)
    edge/                       # (populated in Phase 3)
    layout/                     # (populated in Phase 3)
    poc/                        # (POC components, Phase 4)
  e2e/                          # Playwright tests (future)
  package.json
  tsconfig.json
  tsconfig.app.json
  tsconfig.node.json
  vite.config.ts
  eslint.config.js
  .gitignore
```

---

## Implementation Phases

### Phase 2.1: Create Directory Structure

**Goal**: Establish the directory skeleton.

**Key Steps**:
1. Create `libs/ui/thorg-react-flow/`
2. Create `libs/ui/thorg-react-flow/src/`
3. Create `libs/ui/thorg-react-flow/src/test/`
4. Create `libs/ui/thorg-react-flow/src/components/ReactFlowContainer/`
5. Create `libs/ui/thorg-react-flow/src/components/EdgePatterns/`
6. Create `libs/ui/thorg-react-flow/src/edge/`
7. Create `libs/ui/thorg-react-flow/src/layout/`
8. Create `libs/ui/thorg-react-flow/src/poc/`
9. Create `libs/ui/thorg-react-flow/e2e/`

**Verification**: `ls -la libs/ui/thorg-react-flow/` shows all directories.

---

### Phase 2.2: Create package.json

**Goal**: Define npm package configuration with dependencies.

**File**: `libs/ui/thorg-react-flow/package.json`

```json
{
  "name": "thorg_thorg-react-flow",
  "private": true,
  "version": "0.0.0",
  "type": "module",
  "exports": {
    ".": {
      "types": "./src/index.ts",
      "import": "./src/index.ts"
    }
  },
  "scripts": {
    "dev": "vite",
    "build": "tsc -b && vite build",
    "lint": "eslint .",
    "preview": "vite preview",
    "test": "vitest run && playwright test",
    "test:unit": "vitest",
    "test:unit:run": "vitest run",
    "test:e2e": "playwright test"
  },
  "dependencies": {
    "@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts",
    "@xyflow/react": "^12.0.0",
    "@dagrejs/dagre": "^1.0.0",
    "react": "^19.2.0",
    "react-dom": "^19.2.0"
  },
  "devDependencies": {
    "@eslint/js": "^9.39.1",
    "@playwright/test": "^1.58.0",
    "@testing-library/dom": "^10.4.1",
    "@testing-library/jest-dom": "^6.9.1",
    "@testing-library/react": "^16.3.1",
    "@testing-library/user-event": "^14.7.0",
    "@types/node": "^24.10.1",
    "@types/react": "^19.2.5",
    "@types/react-dom": "^19.2.3",
    "@vitejs/plugin-react": "^5.1.1",
    "eslint": "^9.39.1",
    "eslint-plugin-n": "^17.20.0",
    "eslint-plugin-react-hooks": "^7.0.1",
    "eslint-plugin-react-refresh": "^0.4.24",
    "globals": "^16.5.0",
    "happy-dom": "^20.3.4",
    "typescript": "~5.9.3",
    "typescript-eslint": "^8.46.4",
    "vite": "^7.2.4",
    "vitest": "^4.0.17"
  }
}
```

**Key Decisions**:
- Name uses `thorg_thorg-react-flow` pattern (consistent with other UI libs)
- File-based dependency on `@thorg/core-data-only` for data types
- Same devDependency versions as `thorg-react-primitives` for consistency
- Exports point to source (Vite bundler handles compilation)

**Verification**: `npm ls` in the library directory shows all dependencies resolved.

---

### Phase 2.3: Create TypeScript Configuration Files

**Goal**: Configure TypeScript for Vite-based React library.

#### tsconfig.json
**File**: `libs/ui/thorg-react-flow/tsconfig.json`

```json
{
  "files": [],
  "references": [
    { "path": "./tsconfig.app.json" },
    { "path": "./tsconfig.node.json" }
  ]
}
```

#### tsconfig.app.json
**File**: `libs/ui/thorg-react-flow/tsconfig.app.json`

```json
{
  "compilerOptions": {
    "tsBuildInfoFile": "./node_modules/.tmp/tsconfig.app.tsbuildinfo",
    "target": "ES2022",
    "useDefineForClassFields": true,
    "lib": ["ES2022", "DOM", "DOM.Iterable"],
    "module": "ESNext",
    "types": ["vite/client"],
    "skipLibCheck": true,

    "moduleResolution": "bundler",
    "allowImportingTsExtensions": true,
    "verbatimModuleSyntax": true,
    "moduleDetection": "force",
    "noEmit": true,
    "jsx": "react-jsx",

    "strict": true,
    "noUnusedLocals": true,
    "noUnusedParameters": true,
    "erasableSyntaxOnly": true,
    "noFallthroughCasesInSwitch": true,
    "noUncheckedSideEffectImports": true
  },
  "include": ["src"]
}
```

#### tsconfig.node.json
**File**: `libs/ui/thorg-react-flow/tsconfig.node.json`

```json
{
  "compilerOptions": {
    "tsBuildInfoFile": "./node_modules/.tmp/tsconfig.node.tsbuildinfo",
    "target": "ES2023",
    "lib": ["ES2023"],
    "module": "ESNext",
    "types": ["node"],
    "skipLibCheck": true,

    "moduleResolution": "bundler",
    "allowImportingTsExtensions": true,
    "verbatimModuleSyntax": true,
    "moduleDetection": "force",
    "noEmit": true,

    "strict": true,
    "noUnusedLocals": true,
    "noUnusedParameters": true,
    "erasableSyntaxOnly": true,
    "noFallthroughCasesInSwitch": true,
    "noUncheckedSideEffectImports": true
  },
  "include": ["vite.config.ts"]
}
```

**Key Decisions**:
- Uses Vite bundler mode (not composite/emit for libraries consumed via `file:`)
- Matches patterns from `thorg-react-primitives` exactly
- No project references to other packages (handled by file: dependency)

**Verification**: `npx tsc --noEmit` passes without errors.

---

### Phase 2.4: Create Vite Configuration

**Goal**: Configure Vite for React development and testing.

**File**: `libs/ui/thorg-react-flow/vite.config.ts`

```typescript
import path from 'node:path'
import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // Ensure React resolves to a single instance across all file:-linked packages.
  // Without this, linked packages that have React as a dependency may resolve
  // to their own node_modules/react, causing "Multiple copies of react" errors.
  resolve: {
    alias: {
      'react': path.resolve(__dirname, 'node_modules/react'),
      'react-dom': path.resolve(__dirname, 'node_modules/react-dom'),
    },
  },
  // Pre-bundle the CJS dependency so Vite converts it to ESM.
  // Without this, Vite serves CJS modules directly via /@fs/ causing
  // "does not provide an export named" errors.
  optimizeDeps: {
    include: ['@thorg/core-data-only'],
  },
  test: {
    globals: true,
    // Use happy-dom for fast DOM testing
    environment: 'happy-dom',
    setupFiles: ['./src/test/setup.ts'],
    // Exclude Playwright E2E tests from Vitest
    exclude: ['**/node_modules/**', '**/e2e/**'],
  },
})
```

**Key Decisions**:
- React alias resolution to prevent duplicate React instances (critical for hooks)
- happy-dom over jsdom for ESM compatibility
- Standard test exclusions

**Verification**: `npm run test:unit:run` executes successfully.

---

### Phase 2.5: Create ESLint Configuration

**Goal**: Configure linting for browser-only React library.

**File**: `libs/ui/thorg-react-flow/eslint.config.js`

```javascript
import js from '@eslint/js'
import globals from 'globals'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import tseslint from 'typescript-eslint'
import { defineConfig, globalIgnores } from 'eslint/config'
import nodePlugin from 'eslint-plugin-n'

export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.recommended,
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite,
    ],
    plugins: {
      n: nodePlugin,
    },
    languageOptions: {
      ecmaVersion: 2020,
      globals: globals.browser,
    },
    rules: {
      // Disallow synchronous methods from 'fs' and other modules.
      // This is a browser-based library - no Node.js sync methods should be present.
      'n/no-sync': 'error',
    },
  },
])
```

**Key Decisions**:
- Identical to `thorg-react-primitives` for consistency
- `n/no-sync` rule enforces browser-only code

**Verification**: `npm run lint` passes.

---

### Phase 2.6: Create Source Stub Files

**Goal**: Create minimal source files to verify the library compiles.

#### src/index.ts
**File**: `libs/ui/thorg-react-flow/src/index.ts`

```typescript
/**
 * Top-level barrel for thorg-react-flow.
 *
 * Re-exports the public API for React Flow graph visualization components.
 * This is the entry point referenced by package.json exports.
 */

// Placeholder - components will be exported in Phase 3
export {}
```

#### src/test/setup.ts
**File**: `libs/ui/thorg-react-flow/src/test/setup.ts`

```typescript
/**
 * Vitest setup file for React component testing.
 */
import '@testing-library/jest-dom'
```

**Verification**: `npm run build` completes successfully.

---

### Phase 2.7: Create .gitignore

**Goal**: Exclude build artifacts and dependencies from version control.

**File**: `libs/ui/thorg-react-flow/.gitignore`

```gitignore
# Logs
logs
*.log
npm-debug.log*
yarn-debug.log*
yarn-error.log*
pnpm-debug.log*
lerna-debug.log*

node_modules
dist
dist-ssr
*.local

# Editor directories and files
.vscode/*
!.vscode/extensions.json
.idea
.DS_Store
*.suo
*.ntvs*
*.njsproj
*.sln
*.sw?
.playwright-mcp/
test-results/
playwright-report/
```

---

### Phase 2.8: Update Root build.gradle.kts

**Goal**: Add npm install task and IDEA configuration for the new library.

**File**: `build.gradle.kts` (root)

**Changes Required**:

1. **Add npm install task** (after `npmInstallEditorLib`):

```kotlin
// Task to run npm install for thorg-react-flow (not part of npm workspaces)
val npmInstallReactFlowLib = tasks.register<Exec>("npmInstallReactFlowLib") {
    description = "Runs npm install for thorg-react-flow library"
    group = "build"

    commandLine(npmCmd(), "install")
    workingDir = file("libs/ui/thorg-react-flow")

    // Must run after root npmInstall because react-flow lib has a file: dependency on core-data-only
    mustRunAfter(npmInstall)
}
```

2. **Update prepareBuild task** to include the new npm install:

```kotlin
// Add to prepareBuild dependencies:
dependsOn(npmInstallReactFlowLib)
```

3. **Update IDEA module configuration**:

Add to `excludeDirs`:
```kotlin
file("libs/ui/thorg-react-flow/.ai_out"),
file("libs/ui/thorg-react-flow/.tmp"),
file("libs/ui/thorg-react-flow/dist"),
file("libs/ui/thorg-react-flow/node_modules"),
```

Add to `sourceDirs`:
```kotlin
file("libs/ui/thorg-react-flow/src")
```

**Verification**: `./gradlew prepareBuild` succeeds.

---

### Phase 2.9: Verify npm install

**Goal**: Confirm the library installs successfully.

**Steps**:
1. Run `npm install` in `libs/ui/thorg-react-flow/`
2. Verify `node_modules/` is created
3. Verify `@xyflow/react` and `@dagrejs/dagre` are installed
4. Verify `@thorg/core-data-only` symlink is created

**Verification Commands**:
```bash
cd libs/ui/thorg-react-flow
npm install
npm run lint
npm run test:unit:run
```

---

## Technical Considerations

### React Instance Deduplication
The vite.config.ts includes React alias resolution to prevent the "multiple React instances" error that occurs when file:-linked packages have their own React dependency. This is critical for React hooks to work correctly.

### CJS to ESM Conversion for @thorg/core-data-only
The `@thorg/core-data-only` package is compiled as CommonJS (its tsconfig extends `tsconfig.base.json` which has `"module": "CommonJS"`). Without `optimizeDeps.include`, Vite serves CJS modules directly via `/@fs/` without ESM conversion, causing "does not provide an export named" errors at runtime. This matches the pattern used in `thorg-wysiwyg-editor-ts` for its `@asgard/core-shared` dependency.

### No Gradle Wrapper in Library
Unlike `thorg-wysiwyg-editor-ts`, this library does NOT need its own Gradle wrapper. The root build.gradle.kts handles npm install orchestration. This keeps the library simpler.

### Build Order
The `npmInstallReactFlowLib` task uses `mustRunAfter(npmInstall)` to ensure the root workspace dependencies (including `thorg-core-data-only-ts`) are installed first, since the library has a `file:` dependency on it.

---

## Testing Strategy

### Phase 2 Acceptance Criteria
1. `npm install` in `libs/ui/thorg-react-flow/` succeeds
2. `npm run lint` passes (no errors)
3. `npm run test:unit:run` passes (empty test suite is OK)
4. `npm run build` completes without TypeScript errors
5. `./gradlew npmInstallReactFlowLib` succeeds
6. IntelliJ IDEA recognizes `libs/ui/thorg-react-flow/src` as a source directory

### Smoke Test (Optional)
Create a minimal test to verify the setup:

**File**: `libs/ui/thorg-react-flow/src/index.test.ts`
```typescript
import { describe, it, expect } from 'vitest'

describe('thorg-react-flow library', () => {
  it('should be configured correctly', () => {
    expect(true).toBe(true)
  })
})
```

---

## Open Questions / Decisions Needed

### Resolved
- **Package name**: Using `thorg_thorg-react-flow` (consistent with other UI libs)
- **Gradle integration**: Using root build.gradle.kts npm install task (no separate gradle wrapper)

### For Future Phases
- **Playwright E2E tests**: Directory created but no tests in Phase 2
- **index.html for dev**: Not needed in Phase 2 (add in Phase 4 for POC)

---

## Files to Create Summary

| File | Purpose |
|------|---------|
| `libs/ui/thorg-react-flow/package.json` | NPM package configuration |
| `libs/ui/thorg-react-flow/tsconfig.json` | Root TypeScript config |
| `libs/ui/thorg-react-flow/tsconfig.app.json` | App TypeScript config |
| `libs/ui/thorg-react-flow/tsconfig.node.json` | Node TypeScript config |
| `libs/ui/thorg-react-flow/vite.config.ts` | Vite/Vitest configuration |
| `libs/ui/thorg-react-flow/eslint.config.js` | ESLint configuration |
| `libs/ui/thorg-react-flow/.gitignore` | Git ignore patterns |
| `libs/ui/thorg-react-flow/src/index.ts` | Library entry point (stub) |
| `libs/ui/thorg-react-flow/src/test/setup.ts` | Vitest setup |

## Files to Modify Summary

| File | Changes |
|------|---------|
| `build.gradle.kts` | Add `npmInstallReactFlowLib` task, update `prepareBuild`, update IDEA config |
