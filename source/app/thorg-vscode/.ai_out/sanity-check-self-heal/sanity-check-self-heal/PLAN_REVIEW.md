# Plan Review: Sanity Check Self-Healing

## Executive Summary

The plan is well-structured, follows existing codebase patterns, and correctly identifies the approach for self-healing sanity checks. The architecture is PARETO-aligned - simple Exec tasks rather than complex GradleBuild. Minor clarifications needed around the `validateServerJarIsPresent` task location and Phase 3 requirement interpretation. **With inline adjustments, plan can proceed to implementation.**

## Critical Issues (BLOCKERS)

None identified.

## Major Concerns

### 1. Requirement Interpretation: "Migrate integtest:core under gradle"

- **Concern**: The plan proposes creating an `integtestCore` gradle task that depends on `ensureDevCliJar` and then runs `npm run integtest:core`. However, `testCore` already exists in `build.gradle.kts` (line 528-533) and creates `testCoreUnit` + `testCoreInteg` tasks via `registerVitestTask()`.
- **Why**: The existing `testCoreInteg` task runs `npm run integtest:core`. Adding a new `integtestCore` task would be duplicative and confusing.
- **Suggestion**: Instead of creating a new task, modify the existing `testCore` task chain to depend on `ensureDevCliJar`. This achieves "proper dependency management" without duplication.

**Inline Adjustment Made**: Updated Phase 3 in the plan to modify existing `testCore` rather than creating a new task.

### 2. Location of validateServerJarIsPresent

- **Concern**: The plan mentions renaming `validateServerJarIsPresent` in Phase 2, but this task is defined in `build.gradle.kts` (lines 268-286), not in `sanityCheck.gradle.kts`.
- **Why**: The plan describes it as being "in build.gradle.kts" but the refactoring description suggests it would be moved/refactored alongside the other validate tasks.
- **Suggestion**: Either (a) move `validateServerJarIsPresent` to `sanityCheck.gradle.kts` for consistency, or (b) create `ensureServerJar` in sanityCheck.gradle.kts and leave the original task in build.gradle.kts for backward compatibility.

**Inline Adjustment Made**: Clarified in Phase 2 that `ensureServerJar` will be created in sanityCheck.gradle.kts, leaving original task in build.gradle.kts.

## Simplification Opportunities (PARETO)

### 1. Single Helper Function for Cross-Project Gradle Execution

- **Current approach**: Plan shows inline exec blocks in each ensure task
- **Simpler alternative**: Extract a reusable `invokeKotlinMpTask(taskName: String)` helper function
- **Value**: DRY - three ensure tasks can share the same exec logic

### 2. Consider Not Creating Three Separate "ensure" Tasks

- **Current approach**: Three separate tasks (ensureKotlinJsLibs, ensureServerJar, ensureDevCliJar)
- **Simpler alternative**: Single `ensureAllArtifacts` task with conditional logic
- **Value**: Less task proliferation, simpler dependency graph
- **Tradeoff**: Less granular control - rejected because current approach allows running individual ensures

**Verdict**: Keep separate ensure tasks for SRP compliance.

## Minor Suggestions

1. **Line 53 of plan**: The emoji usage (checkmark) should be controlled - consider using `[OK]` or just text for operational messages per CLAUDE.md guidance.

2. **Phase 4 timing estimate** (10 min for documentation): May be optimistic if error messages need significant rework. Consider 15-20 min.

3. **Acceptance criteria format**: Consider using numbered lists rather than checkbox-style `[ ]` for clearer tracking.

4. **Windows testing**: Plan mentions Windows path handling risk but doesn't include Windows testing in verification steps. Add explicit Windows verification where applicable.

## Strengths

1. **Excellent pattern matching**: The plan correctly identifies and follows existing patterns in `vscTasks.gradle.kts` for the new `copyDevCliJarToVsc` task.

2. **Correct cross-project invocation approach**: Using `Exec` instead of `GradleBuild` matches the existing `copyKotlinArtifacts` pattern in `build.gradle.kts` line 95-101.

3. **Non-breaking approach to DevCliCacher.ts**: Keeping it as fallback is wise - allows gradual migration and maintains backward compatibility.

4. **Configuration cache awareness**: The plan correctly captures paths at configuration time (matching sanityCheck.gradle.kts lines 22-25, 66).

5. **Clear phasing**: Dependencies between phases are well-defined.

6. **Good risk mitigation table**: Identifies key risks with pragmatic mitigations.

7. **Correct destination path**: `.dev_out/thorgDevCli-uberJar.jar` matches the existing `TestPathFinder.thorgDevCliJarPathCached()` implementation.

## Inline Adjustments Made

I have made the following minor adjustments directly in the plan:

1. **Phase 2**: Clarified that `ensureServerJar` creates a new task in sanityCheck.gradle.kts rather than modifying the existing task in build.gradle.kts.

2. **Phase 3**: Changed from "create new integtestCore task" to "modify existing testCoreInteg task to depend on ensureDevCliJar" to avoid duplication.

3. **Added helper function recommendation** to Technical Considerations section.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS (inline adjustments made)
- [ ] NEEDS REVISION
- [ ] REJECTED

**PLAN_ITERATION can be skipped.** The inline adjustments are minor clarifications that don't change the overall approach. The plan is ready for implementation.
