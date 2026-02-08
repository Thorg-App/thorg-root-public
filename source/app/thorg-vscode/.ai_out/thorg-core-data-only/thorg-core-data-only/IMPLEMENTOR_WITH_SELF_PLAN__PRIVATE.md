## Implementation State: COMPLETE (including review feedback)

### What was done (original implementation)
Created `thorg-core-data-only-ts` library and moved `NoteFrontmatter` into it.

### Steps completed (original)
1. Created library directory structure at `libs/core-shared/thorg-core-data-only-ts/`
2. Moved `NoteFrontmatter.ts` from `thorg-core-shared-ts/src/core/thorgClient/data/` to new library at `src/data/note/`
3. Created barrel exports chain: `index.ts` -> `data/index.ts` -> `data/note/index.ts` -> `NoteFrontmatter.ts`
4. Created `package.json` (name: `@thorg/core-data-only`), `tsconfig.json`, `CLAUDE.md`
5. Updated `thorg-core-shared-ts` to depend on new library (package.json + tsconfig.json references)
6. Updated barrel re-export in `thorg-core-shared-ts/src/core/thorgClient/data/index.ts` to use `@thorg/core-data-only`
7. Removed old `NoteFrontmatter.ts` from `thorg-core-shared-ts`
8. Updated root `package.json`: workspaces, dependencies, compile scripts, test scripts
9. Updated root `tsconfig.json`: references, exclude
10. Created vitest configs (unittest + integtest)
11. Added `compile:core-data-only` to both `compile` and `package` npm scripts (before `compile:core-shared`)

### Review feedback addressed
12. Updated `ai_input/memory/auto_load/0_project_overview.md` -- added `thorg-core-data-only-ts` entry and updated `thorg-core-shared-ts` depends-on-directly list
13. Updated `libs/core-shared/thorg-core-shared-ts/CLAUDE.md` -- added dependency mention for `@thorg/core-data-only`

### Verification
- `npm run compile:core-data-only` - passes
- `npm run compile:core-shared` - passes (depends on new library)
- `npm run test:core-data-only` - passes (no tests yet, passWithNoTests)
- `npm run test:core-shared` - all 372 unit tests + 4 integration tests pass

### Remaining
- CLAUDE.md regeneration (`claude_md.generate.all_thorg`) should be run separately to propagate the auto_load changes into the generated CLAUDE.md files.
