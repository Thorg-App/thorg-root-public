# Fix Summary: Library Dependency Violation in thorg-core-shared-ts

## Problem

`thorg-core-shared-ts` (NodeJS-FREE library) was incorrectly importing from `ThorgKotlinMP-thorgCoreNodeJS` (NodeJS-dependent), violating the library layering architecture.

It should import from `ThorgKotlinMP-thorgCoreShared` (NodeJS-FREE).

## Files Changed

### 1. `source/app/thorg-vscode/thorg-core-shared-ts/tsconfig.json`

Changed path mapping from NodeJS to Shared module:

```diff
- "ThorgKotlinMP-thorgCoreNodeJS": ["../kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS"]
+ "ThorgKotlinMP-thorgCoreShared": ["../kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared"]
```

### 2. `source/app/thorg-vscode/thorg-core-shared-ts/vitest.unittest.config.mts`

Changed alias from NodeJS to Shared module:

```diff
- 'ThorgKotlinMP-thorgCoreNodeJS': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS.js'),
+ 'ThorgKotlinMP-thorgCoreShared': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.js'),
```

### 3. `source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/encoding/AsgardBase64UrlEncoder.test.ts`

Changed import statement:

```diff
- import { com } from 'ThorgKotlinMP-thorgCoreNodeJS';
+ import { com } from 'ThorgKotlinMP-thorgCoreShared';
```

### 4. `source/app/thorg-vscode/vitest.intellij.test.config.mts`

Added the Shared module alias (kept NodeJS alias for thorg-core-ts tests):

```diff
- // Kotlin/JS module for cross-platform test vectors
- 'ThorgKotlinMP-thorgCoreNodeJS': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS.js'),
+ // Kotlin/JS modules for cross-platform test vectors
+ 'ThorgKotlinMP-thorgCoreNodeJS': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS.js'),
+ 'ThorgKotlinMP-thorgCoreShared': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.js'),
```

## Verification

Tests pass successfully:

```
Test Files  1 passed (1)
Tests       48 passed (48)
```

All 48 test cases (16 encode, 16 decode, 16 round-trip) pass with the new configuration.

## Architecture Compliance

The fix ensures proper library layering:

- `thorg-core-shared-ts` (NodeJS-FREE) -> `ThorgKotlinMP-thorgCoreShared` (NodeJS-FREE)
- `thorg-core-ts` (NodeJS-dependent) -> `ThorgKotlinMP-thorgCoreNodeJS` (NodeJS-dependent)

This maintains the separation between NodeJS-free and NodeJS-dependent code paths.
