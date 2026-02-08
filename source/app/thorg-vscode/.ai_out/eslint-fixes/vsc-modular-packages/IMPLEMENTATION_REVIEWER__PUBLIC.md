# ESLint Configuration Fixes - Review

## Summary

The changes add comprehensive import restrictions to enforce browser-safety across all browser-safe packages in the workspace. Two key additions were made:

1. **New helper function** `getRestrictedNodeOnlyPackageObjects()` to centralize restrictions for Node.js-only `@thorg` packages (`@thorg/core`, `@thorg/kotlin-core-nodejs`)

2. **Extended restrictions** to all browser-safe packages:
   - `thorg-core-shared-ts` - Added `getRestrictedNodeOnlyPackageObjects()` call
   - `thorg-presentation` - Added full Node.js restrictions (replacing dead `thorg-core-ts` reference)
   - `thorg-vscode-shared-ts` - New section with full browser-safe restrictions
   - `webview` - New section with full browser-safe restrictions

3. **Removed dead code**: The old `thorg-core-ts` restriction in presentation layer was replaced since imports now use `@thorg/core` (covered by the new helper)

## CRITICAL Issues

None found.

## IMPORTANT Issues

None found.

## Suggestions

### 1. Consider extracting browser-safe restriction pattern to reduce duplication

The pattern for browser-safe packages is repeated 4 times (lines 117-147, 171-199, 200-233, 234-261):

```javascript
paths: [
  ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
  ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(contextMessage),
],
patterns: [
  {
    group: ['node:*'],
    message: '...',
  },
],
```

**Suggestion**: Consider adding a helper method like `getBrowserSafeRestrictions(contextMessage)` that returns both `paths` and `patterns` arrays. This would improve DRY compliance.

Example:
```javascript
static getBrowserSafeImportRestrictions(contextMessage) {
  return {
    paths: [
      ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
      ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(contextMessage),
    ],
    patterns: [
      {
        group: ['node:*'],
        message: `Node.js built-ins not allowed. ${contextMessage}`,
      },
    ],
  };
}
```

**Assessment**: This is a minor suggestion. The current implementation is correct and readable. The repetition is acceptable since each section has slightly different base restrictions (vscode, react, etc.).

## Verification Checklist

| Package | Has getRestrictedNodeOnlyPackageObjects() | Has getRestrictedNodePathObjects() | Has node:* pattern | Consistent |
|---------|-------------------------------------------|-----------------------------------|--------------------|------------|
| thorg-core-shared-ts | Yes (line 134-136) | Yes (line 133) | Yes (line 139-142) | Yes |
| thorg-presentation | Yes (line 185-187) | Yes (line 184) | Yes (line 189-194) | Yes |
| thorg-vscode-shared-ts | Yes (line 219-221) | Yes (line 218) | Yes (line 223-228) | Yes |
| webview | Yes (line 248-250) | Yes (line 247) | Yes (line 252-256) | Yes |

## Confirmation

**The implementation is correct.** All four browser-safe packages now have consistent import restrictions that:

1. Block direct Node.js built-in module imports (e.g., `fs`, `path`)
2. Block `node:*` prefixed imports
3. Block Node.js-only `@thorg` packages (`@thorg/core`, `@thorg/kotlin-core-nodejs`)
4. Include appropriate context-specific error messages

The dead `thorg-core-ts` reference has been properly removed and replaced with the more comprehensive `@thorg/core` restriction via the new helper function.

## Files Reviewed

- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/.eslintrc.js`
