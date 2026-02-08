## Completed: Create thorg-core-data-only-ts library

### What was done
- Created new `thorg-core-data-only-ts` library at `libs/core-shared/thorg-core-data-only-ts/`
- Moved `NoteFrontmatter` interface from `thorg-core-shared-ts` into the new library
- Updated `thorg-core-shared-ts` to depend on and re-export from the new library
- Updated all root configuration files (package.json, tsconfig.json)
- Added compile scripts and vitest configurations
- Verified compilation and all existing tests pass

### Files created
- `libs/core-shared/thorg-core-data-only-ts/package.json`
- `libs/core-shared/thorg-core-data-only-ts/tsconfig.json`
- `libs/core-shared/thorg-core-data-only-ts/CLAUDE.md`
- `libs/core-shared/thorg-core-data-only-ts/vitest.unittest.config.mts`
- `libs/core-shared/thorg-core-data-only-ts/vitest.integtest.config.mts`
- `libs/core-shared/thorg-core-data-only-ts/src/index.ts`
- `libs/core-shared/thorg-core-data-only-ts/src/data/index.ts`
- `libs/core-shared/thorg-core-data-only-ts/src/data/note/index.ts`
- `libs/core-shared/thorg-core-data-only-ts/src/data/note/NoteFrontmatter.ts`

### Files modified
- `package.json` (root) - workspaces, dependencies, compile/test scripts
- `tsconfig.json` (root) - references, exclude
- `libs/core-shared/thorg-core-shared-ts/package.json` - added dependency
- `libs/core-shared/thorg-core-shared-ts/tsconfig.json` - added reference
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/index.ts` - re-export from new package

### Files deleted
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/NoteFrontmatter.ts`

### Tests
- `npm run test:core-data-only` - passes (no tests yet, data-only library)
- `npm run test:core-shared` - all 376 tests pass (372 unit + 4 integration)

---

## Review Feedback Addressed

### S1: Project-level overview updated
- **File**: `ai_input/memory/auto_load/0_project_overview.md`
- Added `thorg-core-data-only-ts` entry between `thorg-core-shared-ts` and `asgard-core-shared-ts`
- Updated `thorg-core-shared-ts` depends-on-directly list to include `thorg-core-data-only-ts`

### S2: thorg-core-shared-ts CLAUDE.md updated
- **File**: `libs/core-shared/thorg-core-shared-ts/CLAUDE.md`
- Added dependency mention for `@thorg/core-data-only` (`thorg-core-data-only-ts`)

### Note
- CLAUDE.md regeneration (`claude_md.generate.all_thorg`) should be run separately to propagate the auto_load changes into the generated CLAUDE.md files.
