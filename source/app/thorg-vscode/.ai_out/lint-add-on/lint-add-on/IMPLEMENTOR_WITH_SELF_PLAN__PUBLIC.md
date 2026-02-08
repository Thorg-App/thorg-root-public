# Implementation Complete: Add `n/no-sync` ESLint Rule to `thorg-wysiwyg-editor-ts`

## Summary

Added the `n/no-sync` ESLint rule to the `thorg-wysiwyg-editor-ts` sub-package and updated the parent lint script to also run lint in the sub-package.

## What Was Done

### 1. Added `eslint-plugin-n` dependency
Added `eslint-plugin-n` version `^17.20.0` to the sub-package's devDependencies. This is the modern ESLint 9 flat config compatible fork of `eslint-plugin-node`.

### 2. Configured `n/no-sync` rule
Updated `ui-libs/thorg-wysiwyg-editor-ts/eslint.config.js` to:
- Import `eslint-plugin-n` as `nodePlugin`
- Register the plugin in the config
- Add `'n/no-sync': 'error'` rule with explanatory comment

### 3. Updated parent lint script
Modified the parent `package.json` lint script from:
```json
"lint": "eslint . --ext .ts,.tsx"
```
to:
```json
"lint": "eslint . --ext .ts,.tsx && npm run lint --prefix ui-libs/thorg-wysiwyg-editor-ts"
```

## Files Modified

| File | Change |
|------|--------|
| `ui-libs/thorg-wysiwyg-editor-ts/package.json` | Added `eslint-plugin-n` to devDependencies |
| `ui-libs/thorg-wysiwyg-editor-ts/eslint.config.js` | Added plugin registration and `n/no-sync: 'error'` rule |
| `package.json` | Updated lint script to chain sub-package lint |

## Decisions Made

- **Plugin version**: Used `^17.20.0` which is the latest stable version compatible with ESLint 9
- **Rule name**: The new plugin uses `n/no-sync` (not `node/no-sync`) as the rule name
- **Chaining approach**: Used `npm run lint --prefix <path>` to chain the sub-package lint after the parent lint

## Test Results

- **Sub-package lint**: PASS (no errors or warnings)
- **Parent lint**: PASS (runs both lints; 54 pre-existing warnings unrelated to this change)
- **No new lint violations** introduced by this change

## Notes

- The parent project uses `eslint-plugin-node` (legacy format for ESLint 8), while the sub-package uses `eslint-plugin-n` (modern fork for ESLint 9 flat config). This is expected since they use different ESLint versions.
- The `n/no-sync` rule serves as a safeguard to ensure no Node.js synchronous methods accidentally creep into this browser-based React library.
