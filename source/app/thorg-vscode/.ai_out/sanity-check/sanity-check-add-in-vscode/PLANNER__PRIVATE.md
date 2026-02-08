# PLANNER PRIVATE STATE

## Analysis Summary

### Existing Infrastructure Reviewed

1. **build.gradle.kts** - Current Gradle setup:
   - Has `copyKotlinArtifacts` task calling kotlin-mp's copy tasks
   - Has `validateServerJarIsPresent` task
   - Uses `registerVitestTask()` helper for test task registration
   - Cross-platform support via `isWindows`, `gradleWrapperCmd()`, `npmCmd()`

2. **vscTasks.gradle.kts** (kotlin-mp) - Copy tasks:
   - `copyKotlinJsLibsToVsc` - copies JS libs to `kotlin-libs/`
   - `copyUberServerJarToVsc` - copies server JAR to `server/`

3. **ThorgServerClient.shallowcheck.integtest.ts** - Existing tests:
   - Located in `thorg-core-ts/src/core/thorgClient/`
   - Uses `describe.sequential('ThorgServerClient.shallowcheck.integtest')`
   - Tests: search, ping, graph visualization
   - Fast tests (10s timeout each)

4. **DevCliCacher.ts** - DevCli JAR handling:
   - Original path: `kotlin-mp/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar`
   - Cached path: `.dev_out/thorgDevCli-uberJar.jar`
   - Runtime caching via `DevCliCacher.thorgDevCliJarPathCached()`

5. **TestPathFinder.ts** - Path resolution:
   - Uses process.cwd() (must end with `thorg-vscode`)
   - Handles git worktrees
   - Validates presence of `thorg_root_marker` file

### Key Decisions Made

1. **Gradle-first approach**: All logic in Gradle tasks with thin shell wrappers
   - Rationale: Cross-platform consistency, easier Windows support

2. **Vitest pattern filtering**: Use `--testNamePattern='shallowcheck'`
   - Rationale: Reuses existing test file, fast filtering, no file duplication

3. **DevCli auto-build**: Only component that auto-builds if missing
   - Rationale: Tests need it, but DevCliCacher handles runtime caching anyway

4. **No auto-fix for main artifacts**: Server JAR and JS libs require manual action
   - Rationale: Developers should be aware when rebuilding is needed

### Potential Gotchas

1. **Windows vsce issue**: build.ps1 exists because vsce through Gradle has EBUSY issues
   - Sanity check doesn't use vsce, so should be fine

2. **Gradle daemon on Windows**: May need `--no-daemon` flag
   - build.ps1 already handles this pattern

3. **Path separators**: Gradle handles this, but shell scripts may need care

4. **npm workspaces**: vitest runs from root, should work correctly

### Alternative Approaches Considered

1. **Pure npm approach**: Could use npm scripts only
   - Rejected: Less portable, harder to chain dependencies

2. **Separate vitest config**: Could create `vitest.sanitycheck.config.mts`
   - Rejected: Overkill, pattern matching is sufficient

3. **Task that runs full integ tests**: Could reuse `testCore`
   - Rejected: Too slow for sanity check, pattern filter is better

## Next Steps for Implementor

The plan is complete and implementation-ready. Key points:
- Start with package.json npm script addition (simplest change)
- Then add Gradle tasks incrementally
- Test each task independently before creating aggregate
- Shell wrappers are trivial once Gradle task works
