# Planner Private State: Test Migration to Gradle (v2)

## Session Context
- **Date**: 2026-01-29
- **Branch**: migrate-test-setup-to-gradle-vscode
- **Task**: Migrate test management from package.json npm scripts to Gradle
- **Plan Version**: v2 (revised after review)

## Revision History
- v1: Initial plan with ~30 tasks
- v2: Simplified to ~10 tasks per reviewer feedback

## Analysis Performed

### Files Read (Initial Analysis)
1. `build.gradle.kts` - Existing Gradle infrastructure with cross-platform helpers
2. `gradle.js` - Cross-platform Gradle wrapper (Node.js)
3. `package.json` - Current npm test scripts (lines 505-578 contain scripts)
4. `scripts/run_vscode_visual_tests_if_not_docker.sh` - Shell script for Docker detection

### Files Read (Reviewer Feedback Verification)
5. `src/vitest.unittest.config.mts` - Confirmed `environment: 'node'` (line 8)
6. `src/vitest.integtest.config.mts` - Confirmed `environment: 'node'` (line 8)
7. `PLAN_REVIEW.md` - Full reviewer feedback
8. `PLAN_REVIEWER__PUBLIC.md` - Reviewer summary

## Reviewer Feedback Analysis

### BLOCKING - Docker Skip (ACCEPTED)
**Feedback**: Shell script `run_vscode_visual_tests_if_not_docker.sh` incorrectly skips vitest tests in Docker.

**My Investigation**:
- Checked `src/vitest.unittest.config.mts` line 8: `environment: 'node'`
- Checked `src/vitest.integtest.config.mts` line 8: `environment: 'node'`
- Both use Node.js environment, NOT jsdom or browser
- Conclusion: Reviewer is CORRECT - these tests run fine in Docker

**Resolution**: Delete shell script, run vitest tests unconditionally.

### MAJOR - Task Explosion (ACCEPTED)
**Feedback**: ~30 tasks violates PARETO when ~10 suffices.

**My Analysis**:
- Reviewer correctly identified that watch/coverage modes are rarely used via Gradle
- Individual unit/integ separation adds complexity without value
- Module-level aggregate tasks (unit + integ) match actual usage patterns

**Resolution**:
- Reduced to ~10 tasks
- Keep watch/coverage as direct npm scripts
- Each module task runs unit + integ together

### MINOR - Windows Testing (ACCEPTED)
**Feedback**: Add Windows verification to each phase.

**Resolution**: Added explicit Windows verification steps.

## Key Findings Summary

### vitest Config Locations (for reference during implementation)
```
libs/core-shared/asgard-core-shared-ts/vitest.unittest.config.mts
libs/core-shared/asgard-core-shared-ts/vitest.integtest.config.mts
libs/core-shared/thorg-core-data-only-ts/vitest.unittest.config.mts
libs/core-shared/thorg-core-data-only-ts/vitest.integtest.config.mts
libs/core-shared/thorg-core-shared-ts/vitest.unittest.config.mts
libs/core-shared/thorg-core-shared-ts/vitest.integtest.config.mts
thorg-core-ts/vitest.unittest.config.mts
thorg-core-ts/vitest.integtest.config.mts
thorg-core-ts/vitest.loadtest.config.mts
thorg-presentation/vitest.unittest.config.mts
thorg-presentation/vitest.integtest.config.mts
thorg-vscode-shared-ts/vitest.unittest.config.mts
thorg-vscode-shared-ts/vitest.integtest.config.mts
src/vitest.unittest.config.mts
src/vitest.integtest.config.mts
```

### Final Task Design (v2)

Module-level tasks (7):
- `testAsgardCoreShared` -> `unittest:asgard-core-shared` + `integtest:asgard-core-shared`
- `testCoreDataOnly` -> `unittest:core-data-only` + `integtest:core-data-only`
- `testCore` -> `unittest:core` + `integtest:core`
- `testCoreShared` -> `unittest:core-shared` + `integtest:core-shared`
- `testVscodeShared` -> `unittest:vscode-shared` + `integtest:vscode-shared`
- `testPresentation` -> `unittest:presentation` + `integtest:presentation`
- `testVscodeVitest` -> `test:vscode:unit` + `test:vscode:integ` (NO Docker skip)

Aggregate tasks (5):
- `testWithoutVscWithoutLoad` -> all vitest tests in sequence
- `testVscode` -> `testVscodeVitest` + `runVscodeTestIfNotDocker`
- `testWithoutLoad` -> `validateServerJarIsPresent` + `testWithoutVscWithoutLoad` + `testVscode`
- `test` -> same as `testWithoutLoad`
- `testAll` -> `testWithoutLoad` + `loadtest:core`

## Implementation Notes

### Gradle Helper Function Pattern
```kotlin
fun registerModuleTestTask(
    name: String,
    unitScript: String,
    integScript: String
): TaskProvider<Exec> {
    return tasks.register<Exec>(name) {
        group = "test"
        description = "Runs unit and integration tests for $name"
        workingDir = projectDir
        commandLine(npmCmd(), "run", unitScript, "&&", npmCmd(), "run", integScript)
    }
}
```

Note: May need to use shell wrapper for command chaining on Windows.

### npm Script Update Pattern
```json
// Before
"test": "npm run test_WithoutLoad && echo '...'",

// After
"test": "node gradle.js test",
```

## Status
- [x] Initial analysis complete
- [x] Plan v1 written
- [x] Reviewer feedback received
- [x] Feedback verification (vitest configs checked)
- [x] Plan v2 written (simplified)
- [x] Public communication updated
- [x] Private state updated
- [x] READY FOR IMPLEMENTATION

## Notes for Implementor
1. The shell script Docker skip was a bug, not a feature - deleting it improves test coverage in Docker
2. All existing `runVscodeTestIfNotDocker` logic is correct and unchanged
3. The task order in `testWithoutVscWithoutLoad` should match current npm script order for consistency
