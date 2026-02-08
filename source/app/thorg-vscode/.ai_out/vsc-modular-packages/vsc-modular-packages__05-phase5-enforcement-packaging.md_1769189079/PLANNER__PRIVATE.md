# PLANNER__PRIVATE.md - Phase 5 Internal Notes

## Analysis Date
2026-01-23

## Information Gathered

### Current ESLint Configuration Analysis

The `.eslintrc.js` file already has:

1. **`ThorgCoreSharedTS` helper class** with:
   - `nodeJsBuiltInModules` - comprehensive list of 44 Node.js built-in modules
   - `getRestrictedNodePathObjects()` - generates path restriction objects
   - `nodePrefixPatternMessage` - message for `node:*` pattern restrictions

2. **Existing overrides:**
   - `thorg-core-shared-ts/**/*.ts` - HAS Node.js + vscode + react restrictions
   - `thorg-core-ts/**/*.ts` - vscode + react restrictions (no Node.js - this is correct, it CAN use Node.js)
   - `thorg-presentation/**/*.ts{x}` - vscode + thorg-core-ts restrictions (MISSING Node.js)

3. **MISSING overrides:**
   - `thorg-vscode-shared-ts/**/*.ts` - No override exists
   - `webview/**/*.ts{x}` - No override exists

### Package Dependencies to Restrict

Based on task requirements, browser-safe packages should NOT import:
- Node.js built-ins (all 44 modules + `node:*` pattern)
- `@thorg/core` (Node.js-only package)
- `@thorg/kotlin-core-nodejs` (Node.js-only package)

### Package Constraints Summary

| Package | Can import Node.js | Can import vscode | Can import @thorg/core | Can import @thorg/kotlin-core-nodejs |
|---------|-------------------|-------------------|------------------------|--------------------------------------|
| thorg-core-shared-ts | NO | NO | NO | NO |
| thorg-presentation | NO | NO | NO | NO |
| thorg-vscode-shared-ts | NO | NO | NO | NO |
| webview | NO | NO | NO | NO |
| thorg-core-ts | YES | NO | N/A (self) | YES |

### build.gradle.kts Analysis

Line 62 has `vscePackageArgs`:
```kotlin
val vscePackageArgs = listOf("package", "--allow-missing-repository", "--allow-star-activation")
```

Need to add `--no-dependencies` to work with npm workspaces.

### package.json Analysis

- Already has extensive scripts section
- Need to add `check-dependency-version-consistency` to devDependencies
- Need to add `check:deps` script

## Design Decisions

### DRY Principle for ESLint

The existing `ThorgCoreSharedTS` class can be extended to provide reusable restriction generators. However, since different packages have slightly different restrictions, I'll:

1. Keep the existing `ThorgCoreSharedTS` class for Node.js restrictions
2. Create additional helper functions/constants for the additional package restrictions
3. Each override will compose from these helpers

### Helper Reorganization

Rename `ThorgCoreSharedTS` to `EslintRestrictedImportsHelper` or similar since it's now used by multiple packages, not just thorg-core-shared-ts.

Actually, better to keep it focused and add a new section for the common package restrictions.

## Risk Assessment

1. **Low Risk**: ESLint rule additions - easily reversible, just configuration
2. **Low Risk**: Adding devDependency - no runtime impact
3. **Medium Risk**: `--no-dependencies` flag - needs verification that vsce package still works correctly
   - Mitigation: Test with `npm run gradle:vscePackage` after change

## Verification Plan

1. Run `npm run lint` to verify ESLint rules work correctly
2. Run `npm run check:deps` to verify the new script works
3. Run `npm run gradle:vscePackage` (or `./build.sh`) to verify vsce packaging still works

## Open Questions - None

The task is well-specified and all requirements are clear.
