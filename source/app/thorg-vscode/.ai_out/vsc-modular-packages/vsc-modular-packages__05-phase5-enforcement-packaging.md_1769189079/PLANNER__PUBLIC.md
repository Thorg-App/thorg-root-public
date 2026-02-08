# Phase 5: Enforcement and Packaging Updates - Implementation Plan

## 1. Problem Understanding

### Goal
Add tooling and configuration to enforce browser-safe package boundaries and fix npm workspace compatibility for VSCE packaging.

### Requirements
1. **ESLint Browser-Safe Enforcement**: Prevent browser-safe packages from importing Node.js built-ins or Node.js-only packages
2. **Version Consistency Check**: Add tooling to verify dependency versions are consistent across workspace packages
3. **VSCE Packaging Fix**: Add `--no-dependencies` flag to fix npm workspace compatibility

### Assumptions
- The existing `ThorgCoreSharedTS` helper class in `.eslintrc.js` should be reused and extended
- The KotlinJS output (`kotlin-libs/thorgCoreShared`) does not need ESLint enforcement

## 2. High-Level Architecture

### Browser-Safe Package Dependency Rules

```
Browser-Safe Packages (cannot use Node.js):
  - @thorg/core-shared (thorg-core-shared-ts/)
  - @thorg/presentation (thorg-presentation/)
  - @thorg/vscode-shared (thorg-vscode-shared-ts/)
  - webview/

Node.js-Only Packages (can use Node.js):
  - @thorg/core (thorg-core-ts/)
  - @thorg/kotlin-core-nodejs (kotlin-libs/thorgCoreNodeJS)
```

### ESLint Override Strategy

Each browser-safe package needs restrictions on:
1. Node.js built-in modules (44 modules + `node:*` pattern)
2. `@thorg/core` package (Node.js-only)
3. `@thorg/kotlin-core-nodejs` package (Node.js-only)

Additionally, some packages have extra restrictions (vscode, react, etc.).

## 3. Implementation Phases

### Phase 5.1: Extend ESLint Helper Class

**Goal**: Add reusable helpers for Node.js-only package restrictions

**Files Affected**: `.eslintrc.js`

**Key Steps**:
1. Add constants for Node.js-only packages to the existing `ThorgCoreSharedTS` class:
   - `nodeOnlyThorgPackages = ['@thorg/core', '@thorg/kotlin-core-nodejs']`
2. Add helper method `getRestrictedNodeOnlyPackageObjects()` that generates restriction path objects

**Code Snippet** (helper addition):
```javascript
static nodeOnlyThorgPackages = ['@thorg/core', '@thorg/kotlin-core-nodejs'];

static getRestrictedNodeOnlyPackageObjects(contextMessage) {
  return ThorgCoreSharedTS.nodeOnlyThorgPackages.map((packageName) => ({
    name: packageName,
    message: `Importing "${packageName}" is not allowed here. ${contextMessage}`,
  }));
}
```

**Dependencies**: None

**Verification**: Syntax check - ESLint config loads without errors

---

### Phase 5.2: Update thorg-presentation ESLint Override

**Goal**: Add Node.js restrictions to thorg-presentation (currently missing)

**Files Affected**: `.eslintrc.js`

**Key Steps**:
1. Locate the existing `thorg-presentation/**/*.ts{x}` override (lines 158-178)
2. Add the Node.js built-in module restrictions to the `paths` array
3. Add the `node:*` pattern to the `patterns` array
4. Add the Node.js-only package restrictions (`@thorg/core`, `@thorg/kotlin-core-nodejs`)

**Resulting Override Structure**:
```javascript
{
  files: ['thorg-presentation/**/*.ts', 'thorg-presentation/**/*.tsx'],
  rules: {
    'no-restricted-imports': [
      'error',
      {
        paths: [
          // existing vscode restriction
          // existing thorg-core-ts restriction
          ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
          ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects('thorg-presentation must remain browser-safe.'),
        ],
        patterns: [
          { group: ['node:*'], message: '...' },
        ],
      },
    ],
  },
}
```

**Dependencies**: Phase 5.1

**Verification**: Run `npm run lint` and check for any violations in thorg-presentation

---

### Phase 5.3: Add thorg-vscode-shared-ts ESLint Override

**Goal**: Create new override section for thorg-vscode-shared-ts

**Files Affected**: `.eslintrc.js`

**Key Steps**:
1. Add new override object after the thorg-presentation override
2. Include restrictions for:
   - `vscode` (browser context, no VSCode API)
   - `react` (no UI in messaging layer)
   - All Node.js built-ins
   - `@thorg/core`, `@thorg/kotlin-core-nodejs`
   - `node:*` pattern

**New Override**:
```javascript
// VSCode-shared library restrictions (browser-safe messaging layer)
{
  files: ['thorg-vscode-shared-ts/**/*.ts'],
  rules: {
    'no-restricted-imports': [
      'error',
      {
        paths: [
          {
            name: 'vscode',
            message: 'Importing "vscode" is not allowed in thorg-vscode-shared-ts. This is shared between extension and webview - VSCode API is only available in the extension.',
          },
          {
            name: 'react',
            message: 'Importing "react" is not allowed in thorg-vscode-shared-ts. This is a messaging layer, not a UI layer.',
          },
          ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
          ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects('thorg-vscode-shared-ts must remain browser-safe for webview compatibility.'),
        ],
        patterns: [
          { group: ['node:*'], message: 'Node.js built-ins not allowed in thorg-vscode-shared-ts (browser-safe requirement).' },
        ],
      },
    ],
  },
}
```

**Dependencies**: Phase 5.1

**Verification**: Run `npm run lint`

---

### Phase 5.4: Add webview ESLint Override

**Goal**: Create new override section for webview directory

**Files Affected**: `.eslintrc.js`

**Key Steps**:
1. Add new override object for `webview/**/*.ts{x}` files
2. Include restrictions for:
   - `vscode` (webview cannot access VSCode API directly)
   - All Node.js built-ins
   - `@thorg/core`, `@thorg/kotlin-core-nodejs`
   - `node:*` pattern
3. Note: React IS allowed in webview (it hosts React components)

**New Override**:
```javascript
// Webview restrictions (browser context - runs in iframe)
{
  files: ['webview/**/*.ts', 'webview/**/*.tsx'],
  rules: {
    'no-restricted-imports': [
      'error',
      {
        paths: [
          {
            name: 'vscode',
            message: 'Importing "vscode" is not allowed in webview. Webviews run in an iframe and cannot access the VSCode API directly. Use messaging via @thorg/vscode-shared instead.',
          },
          ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
          ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects('webview runs in browser context and must remain browser-safe.'),
        ],
        patterns: [
          { group: ['node:*'], message: 'Node.js built-ins not allowed in webview (browser context).' },
        ],
      },
    ],
  },
}
```

**Dependencies**: Phase 5.1

**Verification**: Run `npm run lint`

---

### Phase 5.5: Add check-dependency-version-consistency

**Goal**: Add tooling to verify dependency versions across workspace packages

**Files Affected**: `package.json`

**Key Steps**:
1. Add `check-dependency-version-consistency` to `devDependencies`
2. Add `check:deps` script

**Changes to package.json**:

In `devDependencies`:
```json
"check-dependency-version-consistency": "^4.1.0"
```

In `scripts`:
```json
"check:deps": "check-dependency-version-consistency ."
```

**Dependencies**: None

**Verification**: Run `npm install` then `npm run check:deps`

---

### Phase 5.6: Fix VSCE Packaging for npm Workspaces

**Goal**: Add `--no-dependencies` flag to vsce package command

**Files Affected**: `build.gradle.kts`

**Key Steps**:
1. Locate `vscePackageArgs` on line 62
2. Add `"--no-dependencies"` to the list

**Change**:
```kotlin
// Before
val vscePackageArgs = listOf("package", "--allow-missing-repository", "--allow-star-activation")

// After
val vscePackageArgs = listOf("package", "--allow-missing-repository", "--allow-star-activation", "--no-dependencies")
```

**Rationale**: The `--no-dependencies` flag tells vsce to not run `npm install` during packaging. This is necessary because:
- npm workspaces use symlinks for local packages
- vsce's default `npm install` behavior breaks with workspace symlinks
- The dependencies are already bundled by webpack anyway

**Dependencies**: None

**Verification**: Run `./build.sh` or `npm run gradle:vscePackage` and verify .vsix file is created successfully

---

## 4. Technical Considerations

### ESLint Message Clarity
Each restriction message should explain:
1. WHAT is being restricted
2. WHY it's restricted
3. WHERE the code should go instead (when applicable)

### DRY Implementation
The `ThorgCoreSharedTS` class is extended with reusable helpers. The same Node.js module list is shared across all browser-safe package overrides.

### Performance
No performance concerns - ESLint rules are static configuration.

## 5. Testing Strategy

### Phase 5.1-5.4 (ESLint Rules)
1. Run `npm run lint` - should pass if no violations exist
2. Manually test by temporarily adding a forbidden import (e.g., `import * as fs from 'fs'` in a browser-safe package) and verify ESLint catches it
3. Remove the test import

### Phase 5.5 (Version Consistency)
1. Run `npm run check:deps`
2. Should pass if all workspace packages have consistent dependency versions
3. If it fails, it will report which packages have version mismatches

### Phase 5.6 (VSCE Packaging)
1. Run `./build.sh` (Linux/Mac) or the gradle task
2. Verify a `.vsix` file is created in the project directory
3. Optionally install the .vsix in VSCode to verify it works

## 6. Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| ESLint rules too strict | Low | Low | Rules can be adjusted if legitimate use cases are blocked |
| Existing code has violations | Medium | Low | Fix any violations found during verification |
| vsce --no-dependencies breaks packaging | Low | Medium | Test packaging before committing; flag is commonly used with workspaces |

## 7. Summary of Changes

| File | Type of Change |
|------|----------------|
| `.eslintrc.js` | Extend helper class, add 3 new overrides, update 1 existing override |
| `package.json` | Add 1 devDependency, add 1 script |
| `build.gradle.kts` | Add 1 argument to vscePackageArgs |

## 8. Verification Checklist

- [ ] `npm run lint` passes
- [ ] `npm run check:deps` passes
- [ ] `./build.sh` creates .vsix file successfully
- [ ] No existing code has lint violations from new rules
