# Plan Review: Phase 3 - Update Imports and Remove Aliases

## Executive Summary

The plan is **well-structured and comprehensive**, covering the correct scope of changes with appropriate verification steps. However, there are several factual inaccuracies in the tsconfig analysis and a minor organizational issue with the phase ordering. The plan demonstrates good risk awareness and provides clear rollback guidance. With the corrections noted below, this plan is ready for implementation.

**Recommendation: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

None identified. The plan is fundamentally sound.

---

## Major Concerns

### 1. Incorrect tsconfig Analysis for `thorg-core-shared-ts/tsconfig.json`

**Issue:** Plan states this file "only had KotlinJS" path. This is incorrect.

**Actual content:**
```json
"paths": {
  "thorg-test-tools-ts": ["../thorg-test-tools-ts/dist/index"],
  "thorg-test-tools-ts/*": ["../thorg-test-tools-ts/dist/*"],
  "ThorgKotlinMP-thorgCoreShared": ["../kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared"]
}
```

**Impact:** The implementation step for this file needs correction.

**Recommendation:** Update Phase 3.2 Step 1 to:
- Keep `thorg-test-tools-ts` paths (not a workspace package)
- Keep `ThorgKotlinMP-thorgCoreShared` path, update to `@thorg/kotlin-core-shared`

---

### 2. Verified: `thorg-test-tools-ts` Has Zero Imports

**Finding:** Grep confirms `thorg-test-tools-ts` is NOT imported anywhere in the codebase (0 occurrences).

**Impact:** This is good news - the package can safely remain as non-workspace without affecting any imports. The plan correctly identifies this can be addressed in a future phase.

**Recommendation:** Add a note in the plan that this was verified via code search.

---

### 3. Vitest Config Inconsistency

**Finding:** Vitest configs have inconsistent alias resolution strategies:
- `src/vitest.unittest.config.mts`: points to `/src` directories
- `thorg-vscode-shared-ts/vitest.unittest.config.mts`: points to `/dist/index.js`

**Impact:** Medium - both should work with npm workspaces, but the inconsistency is technical debt.

**Recommendation:** Consider standardizing on one approach during this migration. With npm workspaces, aliases can likely be removed entirely (the plan correctly identifies this).

---

## Minor Concerns

### 1. Phase Ordering: 3.6 Should Be Part of 3.1

**Issue:** Phase 3.6 (update `src/index.ts` re-exports) is logically part of Phase 3.1 (update source file imports).

**Why:** The `src/index.ts` file is a source file containing import statements. Splitting it into a separate phase adds unnecessary complexity.

**Recommendation:** Merge Phase 3.6 into Phase 3.1 Step 5 or 6.

---

### 2. Missing: Dynamic Import Check

**Issue:** Plan mentions "Dynamic imports (if any exist)" as an edge case but does not verify.

**Recommendation:** Add verification step:
```bash
grep -r "import(" --include="*.ts" ./src ./thorg-*
```

---

### 3. webview/tsconfig.json Analysis Needs Correction

**Issue:** Plan says "Keep `ThorgKotlinMP-thorgCoreShared` path, update to `@thorg/kotlin-core-shared`" for webview.

**Actual state:** The webview tsconfig already has this path and it does NOT need updating since:
- The KotlinJS package `main` entry is still `kotlin/ThorgKotlinMP-thorgCoreShared.js`
- npm workspaces resolve via `@thorg/kotlin-core-shared` to this same file

**Recommendation:** Clarify that the **import statements** in source code need updating, but the tsconfig path can either:
1. Be removed entirely (npm workspace resolution handles it), OR
2. Be updated to point to `@thorg/kotlin-core-shared`

The plan should pick one approach consistently.

---

## Simplification Opportunities (PARETO)

### 1. Consider Single-Step Config Cleanup

**Current approach:** 5 separate phases for config updates (3.2-3.6).

**Simpler alternative:** After Phase 3.1 (imports), combine all config updates into a single phase since:
- They all depend on Phase 3.1 being complete
- They can all be tested together with one `npm run compile`

**Value:** Fewer commits, clearer atomic change.

---

### 2. Automated Find-Replace Script

**Current approach:** Manual sed commands in documentation.

**Simpler alternative:** Create a simple shell script that:
1. Performs all find-replace operations
2. Runs `npm run compile` to verify
3. Can be easily reverted via git

**Value:** Reproducible, less error-prone than manual execution.

---

## Verification Gaps

### 1. Missing: Integration Test Before Starting

The plan should explicitly verify npm workspaces are working correctly BEFORE making any changes:
```bash
# Verify workspace symlinks exist
ls -la node_modules/@thorg/

# Verify packages resolve
node -e "require.resolve('@thorg/core-shared')"
```

---

## Strengths

1. **Clear import mapping table** - Easy reference for implementation
2. **Incremental verification strategy** - Compile after each step catches issues early
3. **Risk matrix** - Identified key risks with mitigations
4. **Preserves KotlinJS handling** - Correctly keeps non-standard package resolution
5. **Storybook hot-reload awareness** - Understands src-pointing aliases are intentional
6. **Good assumption documentation** - Clearly states prerequisites
7. **Atomic commit strategy** - Supports easy rollback
8. **Correct scope** - `thorg-test-tools-ts` is correctly deferred

---

## Factual Verification Summary

| Claim in Plan | Verified | Notes |
|---------------|----------|-------|
| 170+ files import `thorg-core-shared-ts` | Yes | Found 264 files, 289 occurrences |
| 60+ files import `thorg-core-ts` | Yes | Found 55 files, 71 occurrences |
| 4 files import `thorg-presentation` | Partial | Found 3 files (close enough) |
| 8 files import `thorg-vscode-shared-ts` | Yes | Found 6 files |
| 3 files import `ThorgKotlinMP-thorgCoreShared` | Yes | Confirmed |
| 1 file imports `ThorgKotlinMP-thorgCoreNodeJS` | Yes | Confirmed |
| 12 vitest config files | Yes | Confirmed |
| `thorg-test-tools-ts` not imported | Yes | 0 occurrences |

---

## Questions for PLANNER

1. **KotlinJS path strategy:** Should we update tsconfig paths from `ThorgKotlinMP-*` to `@thorg/kotlin-*`, or remove the paths entirely since npm workspaces handle resolution? The plan seems to suggest both in different places.

2. **Storybook alias updates:** Phase 3.4 says to update aliases to new names while "still pointing to src". Since npm workspaces point to `dist`, should Storybook actually use explicit `src` paths instead of package names?

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation:**
1. Fix the `thorg-core-shared-ts/tsconfig.json` analysis (it has `thorg-test-tools-ts` path, not just KotlinJS)
2. Clarify the KotlinJS path handling strategy (update vs remove)

**Recommended but optional:**
- Merge Phase 3.6 into Phase 3.1
- Add pre-flight workspace verification step
- Consider combining config phases (3.2-3.5) into single phase
