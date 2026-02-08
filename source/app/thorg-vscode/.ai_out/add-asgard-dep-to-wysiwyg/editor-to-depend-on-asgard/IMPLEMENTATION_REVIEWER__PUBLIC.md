# Review: Add asgard-core-shared-ts dependency to thorg-wysiwyg-editor-ts

## Verdict: PASS

The implementation is correct, minimal, and consistent with the project's patterns.

## Summary

The change adds two entries to make `thorg-wysiwyg-editor-ts` depend on `asgard-core-shared-ts`:
1. `package.json`: `"@asgard/core-shared": "file:../../asgard-core-shared-ts"` in `dependencies`
2. `tsconfig.json`: `{ "path": "../../asgard-core-shared-ts" }` in `references`

The `package-lock.json` was also updated accordingly, reflecting the symlink resolution.

## Correctness Verification

### Path correctness
- The relative path `../../asgard-core-shared-ts` from `ui-libs/thorg-wysiwyg-editor-ts/` resolves to `asgard-core-shared-ts/` -- verified correct via filesystem.
- The symlink `node_modules/@asgard/core-shared -> ../../../../asgard-core-shared-ts` is present and correct.

### `file:` protocol vs workspace `*`
- The wysiwyg package is NOT listed in the root `package.json` `workspaces` array, so workspace resolution (`*` or `workspace:*`) would not work.
- Using `file:` protocol is the correct approach for a non-workspace package. This creates a symlink, which functions identically to workspace resolution for development purposes.

### TypeScript project reference
- `asgard-core-shared-ts/tsconfig.json` has `"composite": true`, which is required for `tsc -b` to build it as a project reference.
- Placing the asgard reference first in the `references` array makes build order explicit (though `tsc -b` would resolve it regardless via dependency analysis).

### Consistency with other packages
- `thorg-core-shared-ts` uses `{ "path": "../asgard-core-shared-ts" }` in its tsconfig -- same pattern, different depth. Consistent.
- `thorg-core-shared-ts` uses `"@asgard/core-shared": "*"` in its package.json -- different protocol due to being a workspace member. The deviation to `file:` is correct and intentional.

### Build verification
- `npm run build` in wysiwyg: `tsc -b` successfully builds asgard first, then Vite bundles. Verified.
- All 597 tests pass (38 test files). Verified.

## CRITICAL Issues

None.

## IMPORTANT Issues

None.

## Suggestions

None. The change is minimal, correct, and follows the right patterns for a non-workspace package.

## Question: Should wysiwyg be added to root workspaces?

Considered but NOT recommended. The wysiwyg editor has its own `package-lock.json` and manages its own dependencies independently. Adding it to root workspaces would:
- Merge its dependency tree into the root lock file
- Potentially create version conflicts with the main extension's dependencies
- Remove its ability to evolve independently

The `file:` protocol approach is the right call for a semi-independent sub-project.
