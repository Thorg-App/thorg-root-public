# Plan Review: Sanity Check Implementation

## Executive Summary

The plan is well-structured and follows the PARETO principle by leveraging existing infrastructure (Gradle tasks, vitest, existing shallow check tests). The Gradle-first approach with thin shell wrappers is architecturally sound. However, there are two significant concerns: (1) the DevCli JAR auto-build mechanism adds complexity and slow builds to what should be a fast sanity check, and (2) the `ensureDevCliJarPresent` task conflates validation with build actions, violating SRP.

## Critical Issues (BLOCKERS)

None. The plan is implementable as-is.

## Major Concerns

### 1. DevCli Auto-Build Slows Down Sanity Check

**Concern:** The `ensureDevCliJarPresent` task auto-builds the DevCli JAR if missing (10-30 seconds), defeating the "must run QUICKLY" requirement.

**Why:** A sanity check should validate state, not fix it. If the JAR is missing, the check should fail fast with clear instructions, just like the other validation tasks.

**Suggestion:** Change `ensureDevCliJarPresent` to `validateDevCliJarPresent` - pure validation like the other tasks. The error message should instruct the developer to run the appropriate Gradle task to build it. This keeps sanity check fast (seconds, not 30+ seconds).

### 2. Mixed Responsibility in Task Naming

**Concern:** Task names inconsistently mix "validate" (pure check) with "ensure" (check + fix). This violates POLS.

**Why:** `validateServerJarIsPresent` and `validateKotlinJsLibsPresent` are pure validators. `ensureDevCliJarPresent` auto-builds. This inconsistency makes the sanity check behavior unpredictable.

**Suggestion:** Either all tasks validate-only (recommended for fast sanity check) OR add a separate `--auto-fix` mode for building missing artifacts.

### 3. Test Pattern May Be Fragile

**Concern:** Using `--testNamePattern='shallowcheck'` relies on the describe block naming convention.

**Why:** If someone renames the test file or describe block, the sanity check silently runs zero tests but passes.

**Suggestion:** Use vitest's `--include` pattern instead of `--testNamePattern`:
```
"integtest:sanity": "vitest run -c thorg-core-ts/vitest.integtest.config.mts --include '**/ThorgServerClient.shallowcheck.integtest.ts'"
```

This is more robust - it fails if the file doesn't exist.

## Simplification Opportunities (PARETO)

### 1. Skip DevCli Validation Entirely

**Current:** Validate/build DevCli JAR as part of sanity check.

**Simpler:** DevCli is only needed for advanced integration tests. The shallow check tests start the server via `IntegFactory.integServerProvider.getServerClient()` which uses the server JAR, not DevCli.

**Value:** Faster sanity check. DevCli validation can be a separate task (`validateDevCliJarPresent`) run only when needed.

**Analysis of shallow check tests:** Looking at `ThorgServerClient.shallowcheck.integtest.ts`:
- Uses `IntegFactory.integServerProvider.getServerClient()`
- This uses `thorgServer.jar` (already validated by `validateServerJarIsPresent`)
- DevCli is used by other integration tests for workspace setup, but NOT by shallow check tests

**Recommendation:** Remove DevCli validation from sanityCheck. It's not needed for the shallow check tests.

### 2. Consolidate npm Scripts

**Current:** Add `integtest:sanity` AND `sanity` npm scripts.

**Simpler:** Just add one script. The Gradle task can call `vitest run` directly via Exec task.

**Value:** Less duplication, single source of truth in Gradle.

## Minor Suggestions

1. **Error message format:** The plan specifies `Error:` and `Resolution:` format. Ensure this is consistently applied. (Already good in plan.)

2. **PowerShell wrapper:** Uses `node gradle.js` while bash uses `./gradlew`. Consider consistency - both could use `./gradlew` (or both use `node gradle.js`).

3. **npm script naming:** Consider `sanity-check` (with hyphen) instead of `sanity` for consistency with `sanity_check.sh`.

## Strengths

1. **Gradle-first architecture:** Single source of truth, cross-platform via Gradle's built-in handling.

2. **Leverages existing infrastructure:** Uses existing `validateServerJarIsPresent` task, existing shallow check tests, existing vitest configuration.

3. **Clear phased implementation:** Phases 1-4 are well-scoped and independently testable.

4. **Good testing strategy:** Manual test cases cover clean, partial, and full state scenarios.

5. **Thoughtful open questions:** Q1-Q3 show good consideration of edge cases and alternatives.

6. **Performance considerations documented:** Expected times (15-45s) are explicit, allowing verification.

## Inline Adjustments Made

I am making the following minor inline adjustments directly (these do not require iteration):

1. **Clarification on test pattern robustness** - Added note about using `--include` instead of `--testNamePattern`

2. **DevCli analysis** - Added explicit analysis showing shallow check tests do NOT require DevCli

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale:** The plan is fundamentally sound and can proceed. The major concerns are recommendations for simplification that align with PARETO (80/20) but are not blockers. The implementer should consider:

1. **Strongly recommended:** Remove DevCli validation from sanityCheck (it's not needed for shallow check tests and adds 10-30s).

2. **Recommended:** Use `--include` pattern instead of `--testNamePattern` for robustness.

3. **Nice-to-have:** Consider pure validation-only approach (no auto-build) for all tasks.

---

## Adjusted Implementation Notes for PLANNER/IMPLEMENTER

### Remove DevCli from Sanity Check

The shallow check tests (`ThorgServerClient.shallowcheck.integtest.ts`) only need:
- Server JAR (`thorgServer.jar`) - for starting server via `IntegFactory.integServerProvider.getServerClient()`
- Kotlin JS libs - for importing `@thorg/core-shared`

They do NOT need DevCli JAR. DevCli is used by other integration tests that set up test workspaces.

**Updated task hierarchy:**
```
sanityCheck
+-- validateServerJarIsPresent (existing task)
+-- validateKotlinJsLibsPresent (new task)
+-- runShallowCheckTests (new task)
```

**Remove:**
- `ensureDevCliJarPresent` from sanityCheck

**Expected runtime with this change:** 10-15 seconds (down from 15-45 seconds).

### Robust Test Pattern

Use file inclusion instead of name pattern:
```json
"integtest:sanity": "vitest run -c thorg-core-ts/vitest.integtest.config.mts --include '**/ThorgServerClient.shallowcheck.integtest.ts'"
```

This ensures the sanity check fails if the test file is renamed/deleted rather than silently passing with 0 tests.
