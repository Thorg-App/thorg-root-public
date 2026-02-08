## Review Context

### What I checked
- All 9 new files in `thorg-core-data-only-ts`
- All 5 modified files (root package.json, root tsconfig.json, core-shared package.json, core-shared tsconfig.json, data/index.ts re-export)
- Confirmed old `NoteFrontmatter.ts` deleted
- Compared against `asgard-core-shared-ts` patterns (package.json, tsconfig.json, vitest configs)
- Verified full compilation (`npm run compile`) passes
- Verified `unittest:core-data-only` runs (no tests, passes with `passWithNoTests`)
- Verified `unittest:core-shared` (372 tests pass)
- Checked webpack config -- no alias needed (npm workspaces handles resolution)
- Searched for stale references to `NoteFrontmatter` -- none found
- Checked project-level CLAUDE.md (`0_project_overview.md`) -- NOT updated with new library

### Key Findings
1. Implementation is clean and follows existing patterns well
2. Compile order is correct: asgard-core-shared -> core-data-only -> core-shared -> ...
3. Backward compatibility maintained via re-export in core-shared data/index.ts
4. CLAUDE.md for the new library is succinct and clear
5. Project-level CLAUDE.md / auto_load not updated to mention new library
6. thorg-core-shared-ts CLAUDE.md not updated to mention dependency on core-data-only
7. No dependencies in new package.json (correct for data-only library)
8. `NoteFrontmatter` has no current consumers in TS codebase (only the definition itself)
