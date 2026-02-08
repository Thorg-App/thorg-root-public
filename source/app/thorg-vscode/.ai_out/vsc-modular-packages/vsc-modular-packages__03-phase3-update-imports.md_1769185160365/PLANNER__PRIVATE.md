# PLANNER Private Notes - Phase 3

## Research Completed

### Current State Analysis

**Root package.json (already correct):**
- Workspaces: all 6 packages listed
- Dependencies: already using `@thorg/*` names with `workspace:*`

**Library package.json files (from Phase 1):**
- All have correct `@thorg/*` names

**Webpack aliases (need update):**
- `extensionConfig`: has 6 aliases (5 TS libs + 1 KotlinJS)
- `webviewConfig`: has 9 aliases (4 TS libs + 3 `-src` aliases + 2 KotlinJS)

**TSConfig paths (need update/removal):**
- Root: 5 TS lib paths + 1 KotlinJS
- thorg-core-ts: 1 path (thorg-core-shared-ts)
- thorg-core-shared-ts: 1 path (KotlinJS)
- thorg-presentation: 3 paths (2 TS libs + 1 test-tools)
- thorg-vscode-shared-ts: 1 path (thorg-core-shared-ts)
- webview: 5 paths (4 TS libs + 1 KotlinJS)

**Vitest aliases (need removal):**
- src/vitest.unittest.config.mts: 4 aliases
- thorg-core-ts/vitest.unittest.config.mts: 1 alias
- thorg-presentation/vitest.unittest.config.mts: 1 alias
- thorg-vscode-shared-ts/vitest.unittest.config.mts: 1 alias

**Import counts (approximate from search):**
- thorg-core-shared-ts: ~170 files
- thorg-core-ts: ~60 files
- thorg-presentation: ~4 files
- thorg-vscode-shared-ts: ~8 files
- ThorgKotlinMP-thorgCoreShared: 3 files
- ThorgKotlinMP-thorgCoreNodeJS: 1 file

### Special Cases Noted

1. **thorg-test-tools-ts**: Not part of workspaces, no package.json, not imported anywhere else. Can be ignored for this phase.

2. **KotlinJS packages**: These are special - they're generated from Kotlin and live in `kotlin-libs/`. They need to KEEP their aliases/paths because they're not standard npm packages. However, their names should be updated to `@thorg/kotlin-*`.

3. **Storybook**: Uses src aliases for hot reloading. Should keep pointing to src dirs but update the alias names.

4. **src/index.ts**: Has `export * from 'thorg-core-ts';` which needs to be updated.

### Potential Issues to Watch

1. Some tsconfig files reference `thorg-test-tools-ts` in paths - this should be KEPT since it's not a workspace package.

2. The presentation tsconfig has a reference to test-tools - need to preserve this.

3. Vitest configs have different alias targets (some to src, some to dist) - after npm workspaces, they should resolve correctly without aliases.

## Implementation Notes for Implementer

### Recommended Approach

Use `sed` or similar for batch replacement. The patterns are straightforward:
- Single quotes: `from 'OLD'` -> `from 'NEW'`
- Double quotes: `from "OLD"` -> `from "NEW"`

### Order Matters

Must update source files FIRST (Phase 3.1) before removing aliases/paths. Otherwise compilation will fail during the intermediate state.

### Testing After Each Step

The verification commands in the public plan are correct. Run them after each phase to catch issues early.

### Commit Strategy Recommendation

I recommend:
1. Commit Phase 3.1 (import updates) separately - this is the bulk of the change
2. Combine Phases 3.2-3.6 (config updates) into one commit - they're all related cleanup

## Questions Addressed

1. **Why keep KotlinJS aliases?** - They're not npm packages, they're generated JS from Kotlin compiler. Need explicit path mapping.

2. **Why keep thorg-test-tools-ts paths?** - Not a workspace package, needs explicit resolution.

3. **Why not use @thorg/test-tools?** - It's internal tooling, not a library consumed by others. Could be added later if needed.

---

## REVISION v2 Notes

### Changes Made Based on Plan Review

1. **Fixed `thorg-core-shared-ts/tsconfig.json` analysis**
   - Original plan said it only had KotlinJS path
   - Actual content verified via file read:
     - `thorg-test-tools-ts` paths (must be preserved)
     - `thorg-test-tools-ts/*` paths (must be preserved)
     - `ThorgKotlinMP-thorgCoreShared` path (update to `@thorg/kotlin-core-shared`)

2. **Clarified KotlinJS path strategy**
   - Decision: Keep paths and update names
   - Rationale: While npm workspaces CAN resolve these packages, TypeScript benefits from explicit paths because KotlinJS packages don't have `types` field in package.json
   - The `.d.ts` files exist but aren't declared, so explicit paths ensure reliable IDE tooling

3. **Incorporated optional improvements from reviewer:**
   - Added pre-flight workspace verification step (Phase 3.0)
   - Merged Phase 3.6 into Phase 3.1 (logical grouping)
   - Added dynamic import verification step

### Verification Steps I Took

1. Read `thorg-core-shared-ts/tsconfig.json` directly to confirm actual content
2. Checked `kotlin-libs/thorgCoreShared/package.json` to verify `main` field exists
3. Verified `.d.ts` file exists at `kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.d.ts`
4. Confirmed KotlinJS packages are in root `package.json` workspaces array

### Implementation Risk Notes

- The KotlinJS path handling is the trickiest part
- If TypeScript can't resolve types after removing paths, we may need to add `types` field to KotlinJS package.json files
- Current approach (keep paths, update names) is the safest

### Commit Strategy Recommendation (Updated)

1. Commit Phase 3.0 verification (if any fixes needed)
2. Commit Phase 3.1 (all source file import updates) - one atomic commit
3. Commit Phases 3.2-3.5 together (all config updates) - one atomic commit
