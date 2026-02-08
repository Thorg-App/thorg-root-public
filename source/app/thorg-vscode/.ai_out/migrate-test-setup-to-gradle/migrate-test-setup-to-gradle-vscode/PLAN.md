# Migration Plan: Test Management from npm to Gradle (v2 - Simplified)

## Revision History
| Version | Date | Changes |
|---------|------|---------|
| v2 | 2026-01-29 | Simplified from ~30 tasks to ~10 per reviewer feedback. Removed unnecessary Docker skip for vitest tests. |
| v1 | 2026-01-29 | Initial plan |

## 1. Problem Understanding

### Goal
Migrate test orchestration from npm scripts in `package.json` to Gradle tasks in `build.gradle.kts` for proper cross-platform management, while maintaining backward compatibility with existing npm commands.

### Key Constraints
- Cross-platform support (Windows, macOS, Linux)
- Must preserve existing npm script interface (`npm run test`, `npm run test:core`, etc.)
- Must handle Docker environment detection for `vscode-test` only (requires X11)
- vitest configuration files are scattered across modules

### Assumptions
- The existing `gradle.js` wrapper works correctly on all platforms
- The `npmCmd()` helper in `build.gradle.kts` handles cross-platform npm invocation
- Docker detection via `/.dockerenv` file is reliable across Linux Docker environments

### Reviewer Feedback Applied
1. **ACCEPTED - Docker skip removal**: Confirmed `test:vscode:unit` and `test:vscode:integ` use `environment: 'node'` in their vitest configs. The shell script Docker skip was overly conservative. These tests will run unconditionally.
2. **ACCEPTED - Task simplification**: Reduced from ~30 tasks to ~10 aggregate tasks. Watch/coverage modes remain as direct npm scripts.
3. **ACCEPTED - Windows testing**: Added explicit Windows verification steps to each phase.

## 2. High-Level Architecture

### Current State (Before Migration)
```
package.json scripts  -->  npm run  -->  vitest (directly)
                      -->  npm run  -->  bash scripts (Docker detection - UNNECESSARY for vitest)
                      -->  npm run  -->  gradle.js (some tasks)
```

### Target State (After Migration)
```
package.json scripts  -->  npm run gradle -- <task>  -->  Gradle tasks  -->  npm/vitest commands
                                                                         -->  Docker detection (vscode-test ONLY)
```

### Key Design Principles
1. **PARETO**: ~10 aggregate tasks deliver 80% of value with 30% of code
2. **Thin Wrappers**: npm scripts delegate to Gradle for orchestration
3. **Direct Access**: Watch/coverage modes stay as npm scripts (already work)

## 3. Implementation Phases

### Phase 1: Create Aggregate Vitest Tasks

**Goal**: Create a single helper function and register aggregate test tasks that run unit+integ tests per module.

**Components Affected**: `build.gradle.kts`

**Key Steps**:
1. Create a helper function to run a sequence of npm test scripts:
   ```kotlin
   fun registerNpmScriptTask(
       taskName: String,
       description: String,
       vararg scripts: String
   ): TaskProvider<Exec>
   ```

2. Register module-level test tasks (each runs unit + integ for that module):
   - `testAsgardCoreShared` -> runs `unittest:asgard-core-shared` then `integtest:asgard-core-shared`
   - `testCoreDataOnly` -> runs `unittest:core-data-only` then `integtest:core-data-only`
   - `testCore` -> runs `unittest:core` then `integtest:core`
   - `testCoreShared` -> runs `unittest:core-shared` then `integtest:core-shared`
   - `testVscodeShared` -> runs `unittest:vscode-shared` then `integtest:vscode-shared`
   - `testPresentation` -> runs `unittest:presentation` then `integtest:presentation`
   - `testVscodeVitest` -> runs `test:vscode:unit` then `test:vscode:integ` (NO Docker skip - these are Node.js tests)

**Dependencies**: None

**Verification**:
- Linux/macOS: `./gradlew testCore` matches `npm run test:core`
- Windows: `gradlew.bat testCore` matches `npm run test:core`

---

### Phase 2: Create Cross-Module Aggregate Tasks

**Goal**: Create composite tasks that orchestrate multiple module tests.

**Components Affected**: `build.gradle.kts`

**Key Steps**:
1. Create `testWithoutVscWithoutLoad` task:
   - Runs all vitest tests in sequence (matches current `test_WithoutVSC_WithoutLoad`)
   - Order: asgard-core-shared -> core-data-only -> core-shared -> core -> vscode-shared -> presentation -> vscode-vitest
   - Note: This runs `testVscodeVitest` UNCONDITIONALLY (not Docker-dependent)

2. Create `testVscode` task:
   - Depends on: `testVscodeVitest` (runs unconditionally)
   - Depends on: `runVscodeTestIfNotDocker` (already exists, skips in Docker)

3. Create `testWithoutLoad` task:
   - Depends on: `validateServerJarIsPresent` (already exists)
   - Depends on: `testWithoutVscWithoutLoad`
   - Depends on: `testVscode`

4. Create `test` task:
   - Same as `testWithoutLoad` (main entry point)

5. Create `testAll` task:
   - Depends on: `testWithoutLoad`
   - Runs: `loadtest:core` via npm

**Dependencies**: Phase 1

**Verification**:
- Linux/macOS: `./gradlew test` matches `npm run test`
- Windows: `gradlew.bat test` matches `npm run test`
- Docker: `./gradlew test` runs all vitest tests, skips only vscode-test

---

### Phase 3: Update package.json Scripts

**Goal**: Update aggregate npm scripts to delegate to Gradle while keeping individual vitest scripts.

**Components Affected**: `package.json`

**Key Steps**:
1. Update aggregate test scripts to delegate to Gradle:
   ```json
   "test_WithoutVSC_WithoutLoad": "node gradle.js testWithoutVscWithoutLoad",
   "test_WithoutLoad": "node gradle.js testWithoutLoad",
   "test": "node gradle.js test",
   "testAll": "node gradle.js testAll",
   "test:core": "node gradle.js testCore",
   "test:presentation": "node gradle.js testPresentation",
   "test:core-shared": "node gradle.js testCoreShared",
   "test:vscode-shared": "node gradle.js testVscodeShared",
   "test:asgard-core-shared": "node gradle.js testAsgardCoreShared",
   "test:core-data-only": "node gradle.js testCoreDataOnly",
   "test:vscode": "node gradle.js testVscode"
   ```

2. Keep ALL individual vitest scripts unchanged:
   - `unittest:core`, `unittest:core:watch`, `unittest:core:coverage`
   - `integtest:core`, etc.
   - These remain direct npm -> vitest for developer convenience

**Dependencies**: Phase 2

**Verification**:
- All platforms: `npm run test` works identically to before
- All platforms: `npm run unittest:core:watch` still works (direct vitest)

---

### Phase 4: Remove Obsolete Shell Script

**Goal**: Clean up the shell script that was incorrectly skipping vitest tests in Docker.

**Components Affected**: `scripts/run_vscode_visual_tests_if_not_docker.sh`

**Key Steps**:
1. Verify all tests pass with the new Gradle tasks
2. Delete `scripts/run_vscode_visual_tests_if_not_docker.sh`
3. Note: This script incorrectly skipped `test:vscode:unit` and `test:vscode:integ` in Docker, but these are Node.js tests (`environment: 'node'` in vitest config) that run fine in Docker.

**Dependencies**: Phase 3

**Verification**:
- Docker: `npm run test` runs all vitest tests (including vscode unit/integ)
- Docker: Only `vscode-test` is skipped (as it requires X11)

---

## 4. Technical Considerations

### Gradle Task Naming Convention
- camelCase matching Gradle conventions
- Pattern: `test<Module>` (e.g., `testCore`, `testPresentation`)
- Aggregate: `testWithoutLoad`, `testAll`

### Cross-Platform npm Invocation
Existing pattern handles this:
```kotlin
fun npmCmd(): String = if (isWindows) "npm.cmd" else "npm"
```

### Docker Detection
Only needed for `vscode-test` (already implemented in `runVscodeTestIfNotDocker`):
```kotlin
val inDocker = File("/.dockerenv").exists()
```
vitest tests do NOT need Docker detection - they use `environment: 'node'`.

### Task Dependencies
- Use `dependsOn` for required sequential execution
- Use `mustRunAfter` for optional ordering

### Error Handling
Gradle `Exec` tasks propagate non-zero exit codes correctly.

### Windows-Specific Considerations
- Use `gradlew.bat` instead of `./gradlew`
- npm commands use `npm.cmd` via `npmCmd()` helper
- Command line length (8191 char Windows limit) - not a concern for our commands

## 5. Testing Strategy

### Key Scenarios to Test
1. **Happy path**: All tests pass on Windows, macOS, Linux
2. **Docker environment**: vitest tests run, vscode-test skipped
3. **Test failure**: Non-zero exit code propagated
4. **Individual module**: `./gradlew testCore` runs only core tests

### Integration Points Requiring Tests
1. `npm run test` -> Gradle -> npm -> vitest
2. Docker detection only affects `vscode-test`

### Edge Cases
- Running from different working directories
- Mixed test outcomes (some modules pass, some fail)

### Rollback Procedure
If issues arise:
1. Revert `package.json` changes (restore direct npm script calls)
2. Revert `build.gradle.kts` changes (remove new tasks)
3. Restore `scripts/run_vscode_visual_tests_if_not_docker.sh` if deleted
4. Git: `git checkout HEAD~1 -- package.json build.gradle.kts scripts/`

## 6. Open Questions / Decisions Needed

### Resolved
1. **Docker skip for vitest**: NOT needed - confirmed `environment: 'node'` in configs
2. **Task count**: ~10 aggregate tasks (not ~30 individual tasks)
3. **Watch/coverage in Gradle**: Keep as direct npm scripts (already work)

### Remaining (Low Priority)
1. **Parallel test execution**: Could Gradle run independent module tests in parallel? (Out of scope for this migration - can be added later)
2. **vitest.intellij.test.config.mts**: Exists in codebase but not referenced in npm scripts. Investigate separately if needed.

---

## Summary: Final Task List

### New Gradle Tasks (~10)
```kotlin
// Module-level tasks
testAsgardCoreShared   // unit + integ
testCoreDataOnly       // unit + integ
testCore               // unit + integ
testCoreShared         // unit + integ
testVscodeShared       // unit + integ
testPresentation       // unit + integ
testVscodeVitest       // unit + integ (runs unconditionally - NO Docker skip)

// Aggregate tasks
testWithoutVscWithoutLoad  // All vitest tests (runs unconditionally)
testVscode                 // testVscodeVitest + runVscodeTestIfNotDocker
testWithoutLoad            // validateServerJar + testWithoutVscWithoutLoad + testVscode
test                       // Same as testWithoutLoad
testAll                    // + load tests

// Already exist (no changes needed)
validateServerJarIsPresent
runVscodeTestIfNotDocker
```

### Files to Modify
| File | Changes |
|------|---------|
| `build.gradle.kts` | Add ~10 new test tasks with helper function |
| `package.json` | Update ~10 aggregate test scripts to delegate to Gradle |
| `scripts/run_vscode_visual_tests_if_not_docker.sh` | Delete (incorrect Docker skip logic) |

### Estimated Effort
- Phase 1: 30 minutes (module tasks)
- Phase 2: 20 minutes (aggregate tasks)
- Phase 3: 20 minutes (package.json updates)
- Phase 4: 10 minutes (cleanup)

**Total: ~1.5 hours** (reduced from ~3 hours in v1)
