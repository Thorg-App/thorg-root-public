# Move Core-Shared Libraries - Public Summary

## Completed: Move core-shared libraries to libs/core-shared/

### What was done
- Moved `asgard-core-shared-ts/` and `thorg-core-shared-ts/` into `libs/core-shared/` subdirectory using `git mv`
- Updated all references across the codebase: tsconfig.json files, vitest configs, package.json, eslintrc, storybook config, wysiwyg editor configs
- npm package names remain unchanged (`@asgard/core-shared`, `@thorg/core-shared`)

### Verification
- `npm install` - succeeded
- `npm run compile` - succeeded (both extension and webview webpack bundles)
- All unit tests pass: 1365+ tests across all libraries
- All integration tests that don't require a server pass
- Lint passes with only pre-existing warnings

### Files Modified (27 files total)
- 2 directories moved via `git mv`
- 6 files inside moved libraries updated (tsconfig, vitest configs)
- 19 files in dependent libraries/configs updated (tsconfig, vitest, package.json, eslintrc, storybook)
