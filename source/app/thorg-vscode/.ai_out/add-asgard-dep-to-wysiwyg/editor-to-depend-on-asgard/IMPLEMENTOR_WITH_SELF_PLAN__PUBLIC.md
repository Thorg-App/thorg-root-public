# Add asgard-core-shared-ts dependency to thorg-wysiwyg-editor-ts

## What was done

Added a dependency from `thorg-wysiwyg-editor-ts` on `asgard-core-shared-ts` using a relative `file:` path, with TypeScript project references ensuring asgard is built first when its `dist/` doesn't exist.

## Changes

### 1. package.json - npm dependency
Added `"@asgard/core-shared": "file:../../asgard-core-shared-ts"` to dependencies.
Uses `file:` protocol (not workspace `*`) because wysiwyg is outside the npm workspaces.

### 2. tsconfig.json - TypeScript project reference
Added `{ "path": "../../asgard-core-shared-ts" }` as the first entry in `references`.
Since asgard has `composite: true`, `tsc -b` will automatically build it first if its output is missing or stale.

## Verification

- `npm install` in wysiwyg: Created symlink `node_modules/@asgard/core-shared -> ../../../../asgard-core-shared-ts`
- Deleted `asgard-core-shared-ts/dist/`, ran wysiwyg `npm run build`: `tsc -b` rebuilt asgard first, then Vite bundled successfully
- Root `./compile.sh`: Passed successfully, no regressions
