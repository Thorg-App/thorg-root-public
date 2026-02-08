# ESLint Configuration Fixes

## Summary

Fixed two ESLint configuration issues in `.eslintrc.js` related to the vsc-modular-packages migration.

## Changes Made

### 1. Added Missing `@thorg/core` Import Restriction for `thorg-core-shared-ts`

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/.eslintrc.js`

**Problem:** The `thorg-core-shared-ts` ESLint rules blocked Node.js built-in modules but did NOT block importing `@thorg/core` (the Node.js-dependent package). This meant a developer could accidentally import `@thorg/core` into the browser-safe `thorg-core-shared-ts` package.

**Fix:** Added `getRestrictedNodeOnlyPackageObjects()` to the `thorg-core-shared-ts` override section (lines 134-136):

```javascript
...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(
  'thorg-core-shared-ts must remain browser-safe.'
),
```

### 2. Removed Dead `thorg-core-ts` Restriction from Presentation Layer

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/.eslintrc.js`

**Problem:** The presentation layer ESLint rules still referenced the OLD package name `thorg-core-ts`, which no longer exists after migration to `@thorg/core`. The `getRestrictedNodeOnlyPackageObjects()` method already blocks `@thorg/core`, making the old rule dead code.

**Fix:** Removed the obsolete `thorg-core-ts` restriction object from the presentation layer rules.

## Verification

- Ran `./compile.sh` - completed successfully with no errors.

## Files Modified

- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/.eslintrc.js`
