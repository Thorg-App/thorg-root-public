# Cleanup: Removed Unused Dendron YAML TypeScript Parsing Code

## Summary

Removed dead code from `thorg-core-ts` that was exported but never imported or used in production.

## What Was Removed

### Entire Directory Deleted
`thorg-core-ts/src/core/thirdPartyInteg/` (and all subdirectories)

This included:
- `dendron/yaml/DendronYamlFile.ts`
- `dendron/yaml/DendronYamlParser.ts`
- `dendron/yaml/DendronYamlFile.integtest.ts`
- `dendron/yaml/DendronYamlFile.test.ts`
- `dendron/yaml/index.ts`
- `dendron/yaml/constants/DendronYamlConstants.ts`
- `dendron/yaml/constants/index.ts`
- `dendron/yaml/data/DendronVaultEntry.ts`
- `dendron/yaml/data/DendronYamlRawTypes.ts`
- `dendron/yaml/data/index.ts`
- `dendron/yaml/exception/DendronYamlError.ts`
- `dendron/yaml/exception/index.ts`

### Export Removed
From `thorg-core-ts/src/core/index.ts`:
```typescript
// Removed this line:
export * from './thirdPartyInteg/dendron/yaml';
```

## Verification Status

| Check | Result |
|-------|--------|
| Compilation (`./compile.sh`) | PASSED |
| Core unit tests (`npm run test:core`) | PASSED |
| VSCode vitest tests | PASSED (298 tests) |
| VSCode integration tests | PASSED (7 tests) |
| VSCode-test (electron tests) | SKIPPED (environment limitation: no X server) |

## Notes

- The `dendron/` directory only contained `yaml/`, so it was removed entirely
- The `thirdPartyInteg/` directory only contained `dendron/`, so it was removed entirely
- This was verified dead code - no imports found in `src/`, `webview/`, `thorg-presentation/`, or `thorg-core-shared-ts/`
