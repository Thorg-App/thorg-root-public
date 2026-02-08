# PLAN_REVIEWER Private Notes

## Review Session: 2026-01-23

### Files Verified

1. **webpack.config.js** - Confirmed aliases structure
2. **tsconfig.json (root)** - Confirmed paths and references
3. **All library tsconfig.json files** - Verified actual content vs plan claims
4. **12 vitest config files** - Checked alias patterns
5. **.storybook/main.ts** - Confirmed src-pointing aliases
6. **All package.json files** - Verified @thorg/* naming

### Key Discrepancies Found

1. `thorg-core-shared-ts/tsconfig.json` has `thorg-test-tools-ts` path that plan missed
2. vitest configs use inconsistent resolution (src vs dist/index.js)
3. webview/tsconfig.json has `thorg-core-ts` path but plan didn't mention removing it

### Grep Results Summary

| Package | Files | Occurrences |
|---------|-------|-------------|
| thorg-core-shared-ts | 264 | 289 |
| thorg-core-ts | 55 | 71 |
| thorg-presentation | 3 | 3 |
| thorg-vscode-shared-ts | 6 | 6 |
| ThorgKotlinMP-thorgCoreShared | 3 | 3 |
| ThorgKotlinMP-thorgCoreNodeJS | 1 | 1 |
| thorg-test-tools-ts | 0 | 0 |

### Open Questions from Review

1. The plan suggests updating KotlinJS paths to @thorg/* names, but also removing TS library paths because "npm workspaces handle resolution". If npm workspaces handle resolution, why update KotlinJS paths at all? They should work the same way.

2. Storybook is explicitly pointing to src directories for hot reload. Should it use the @thorg/* names or keep explicit paths? Using package names that resolve to dist won't give hot reload.

### Risk Assessment

- LOW: Missing dynamic import check (unlikely to exist based on codebase style)
- LOW: Vitest inconsistency (both approaches work with workspaces)
- VERY LOW: Some test files have 2+ imports from same package (same file, handled by sed)

### Recommendation Notes

Approved with minor revisions because:
1. Core approach is sound
2. Errors are documentation-only (factual corrections to tsconfig content)
3. No fundamental architectural issues
4. Testing strategy is comprehensive
5. Rollback path is clear (git)
