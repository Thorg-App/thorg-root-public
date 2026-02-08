# IMPLEMENTOR_WITH_SELF_PLAN - Private Context

## Task: Add `node/no-sync` ESLint rule to `thorg-wysiwyg-editor-ts`

## Status: COMPLETED

## Plan

**Goal**: Add `n/no-sync` rule to sub-package and wire parent lint to also run sub-package lint.

**Steps**:
1. [x] Add `eslint-plugin-n` to sub-package devDependencies
2. [x] Configure `n/no-sync: 'error'` rule in sub-package's ESLint flat config
3. [x] Update parent `package.json` lint script to chain sub-package lint
4. [x] Install dependencies in sub-package
5. [x] Run lint to verify no new errors

## Files Modified

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/package.json`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/eslint.config.js`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/package.json`

## Implementation Notes

- Used `eslint-plugin-n` version `^17.20.0` which is compatible with ESLint 9 flat config
- The parent uses `eslint-plugin-node` (legacy) while sub-package uses `eslint-plugin-n` (modern fork for flat config)
- Rule is named `n/no-sync` in the new plugin (vs `node/no-sync` in legacy)
- The sub-package lint is chained via `npm run lint --prefix ui-libs/thorg-wysiwyg-editor-ts`

## Testing

- `npm install` in sub-package: SUCCESS (added 601 packages)
- `npm run lint` in sub-package: PASS (no errors)
- `npm run lint` in parent: PASS (runs both parent ESLint and sub-package ESLint)
  - Pre-existing warnings (54) unrelated to this change
  - No new errors introduced
