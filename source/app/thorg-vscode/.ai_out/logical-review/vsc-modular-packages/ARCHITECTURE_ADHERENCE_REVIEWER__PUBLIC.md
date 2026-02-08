# Architecture Adherence Review: vsc-modular-packages

**Reviewer**: Architecture Adherence Reviewer
**Branch**: vsc-modular-packages
**Diversion commit**: 84745986e8d0640af1cd563b953b42c1473ed876
**Review Date**: 2026-01-23

## Summary

Reviewed the npm workspace package refactoring changes which converts internal TypeScript libraries into scoped npm workspace packages (`@thorg/*`). The review focused on:

1. **Dependency constraint adherence** - Layer hierarchy and direction
2. **Browser-safe vs Node.js context enforcement** - ESLint rules and package dependencies
3. **Import migration correctness** - No layering violations in import changes
4. **Workspace configuration** - Proper npm workspace setup

## Findings

### CRITICAL: None

No blocking issues found. The architecture changes correctly maintain the layering hierarchy.

### IMPORTANT

#### 1. Missing ESLint enforcement for `@thorg/core-shared` importing `@thorg/core`

**Location**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/.eslintrc.js` (lines 116-143)

**Issue**: The `thorg-core-shared-ts` ESLint rules correctly restrict Node.js built-ins but do NOT explicitly prevent importing `@thorg/core` (the Node.js-allowed package). While `@thorg/core` is not listed in the restricted paths for `thorg-core-shared-ts`, the `getRestrictedNodeOnlyPackageObjects()` method was added to OTHER packages (presentation, vscode-shared, webview) but NOT to core-shared itself.

**Impact**: A developer could accidentally import `@thorg/core` into `@thorg/core-shared`, violating the browser-safe constraint. The npm dependency graph (`@thorg/core-shared` does not depend on `@thorg/core`) provides some protection, but ESLint would provide compile-time feedback.

**Current state in `.eslintrc.js` for `thorg-core-shared-ts`**:
```javascript
{
  files: ['thorg-core-shared-ts/**/*.ts'],
  rules: {
    'no-restricted-imports': [
      'error',
      {
        paths: [
          { name: 'vscode', ... },
          { name: 'react', ... },
          ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
          // MISSING: ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(...)
        ],
        ...
      }
    ]
  }
}
```

**Recommendation**: Add the `getRestrictedNodeOnlyPackageObjects()` call to the `thorg-core-shared-ts` ESLint override to explicitly prevent importing `@thorg/core` and `@thorg/kotlin-core-nodejs`.

---

#### 2. Old package name still referenced in ESLint restriction

**Location**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/.eslintrc.js` (line 182-185)

**Issue**: The presentation layer ESLint rules still reference the OLD package name `thorg-core-ts`:
```javascript
{
  name: 'thorg-core-ts',
  message: 'Importing "thorg-core-ts" is not allowed in the presentation library...'
}
```

**Impact**: This restriction is now ineffective since imports have migrated to `@thorg/core`. The `getRestrictedNodeOnlyPackageObjects()` correctly blocks `@thorg/core`, but the old rule is technical debt.

**Recommendation**: Remove the old `thorg-core-ts` restriction since all imports now use `@thorg/core` and `getRestrictedNodeOnlyPackageObjects()` handles this.

---

### OPTIONAL

#### 1. Documentation in task files references `workspace:*` protocol

**Location**: Task documentation files in `doc/plan_non_symlinked/vsc-modular-packages/tasks/done/`

**Issue**: Several task files (e.g., 04-phase4-workspace-dependencies.md) document using `workspace:*` syntax which is a pnpm/yarn feature. The implementation correctly uses `*` for npm compatibility, and the Implementation Notes section clarifies this, but the code examples still show `workspace:*`.

**Impact**: Minor confusion for future readers. The Implementation Notes section does clarify the actual approach used.

**Recommendation**: Low priority - consider updating code examples to match actual implementation (`*` instead of `workspace:*`).

---

#### 2. Version consistency tool could catch React peerDependency drift

**Location**: `thorg-presentation/package.json` - `peerDependencies`

**Issue**: React is specified as `^18.2.0` in peerDependencies. The root package.json has React as a regular dependency. The `check-dependency-version-consistency` tool was added, which is good practice.

**Impact**: None currently, but worth noting that peerDependencies should be monitored for compatibility.

**Status**: Already mitigated by addition of `check:deps` script.

---

## Verification Results

### Dependency Graph Compliance

| Package | Declared Dependencies | Layering Correct |
|---------|----------------------|------------------|
| `@thorg/core-shared` | `@thorg/kotlin-core-shared` | YES - browser-safe KotlinJS |
| `@thorg/core` | `@thorg/core-shared`, `@thorg/kotlin-core-nodejs` | YES - Node.js allowed |
| `@thorg/presentation` | `@thorg/core-shared` | YES - browser-safe only |
| `@thorg/vscode-shared` | `@thorg/core-shared` | YES - browser-safe only |

**No circular dependencies detected.**
**No upward dependencies (e.g., core-shared depending on core).**

### Browser-Safe Enforcement

| Package | Node.js Built-ins Blocked | Node.js @thorg Packages Blocked |
|---------|---------------------------|--------------------------------|
| `thorg-core-shared-ts` | YES | PARTIAL (see IMPORTANT #1) |
| `thorg-presentation` | YES | YES |
| `thorg-vscode-shared-ts` | YES | YES |
| `webview` | YES | YES |

### Import Migration Verification

- Searched for layering violations (browser-safe packages importing `@thorg/core`): **NONE FOUND**
- All imports correctly migrated from old names to new `@thorg/*` names
- No cross-layer violations detected in the diff

### Webpack Configuration

- TS library aliases correctly removed (handled by npm workspaces)
- KotlinJS aliases correctly retained (non-standard package structure)
- Storybook aliases updated to new names

### VSCE Packaging

- `--no-dependencies` flag correctly added to `build.gradle.kts`
- This addresses known vsce/workspaces incompatibility since webpack bundles everything

---

## Approval Status

**APPROVED WITH CONDITIONS**

The architecture changes are sound and maintain proper layering. The workspace configuration is correct and dependency enforcement through ESLint is comprehensive.

**Conditions for full approval**:

1. **(IMPORTANT)** Add `getRestrictedNodeOnlyPackageObjects()` to `thorg-core-shared-ts` ESLint rules to explicitly block `@thorg/core` imports.

2. **(Minor)** Remove the obsolete `thorg-core-ts` restriction from presentation layer ESLint rules.

These are straightforward fixes that strengthen the compile-time enforcement of the architecture constraints.
