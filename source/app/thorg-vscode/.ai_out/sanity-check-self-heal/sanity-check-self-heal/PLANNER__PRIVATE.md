# PLANNER__PRIVATE.md - Sanity Check Self-Heal

## Analysis Summary

### Key Files Analyzed

1. **sanityCheck.gradle.kts** (thorg-vscode)
   - Current validation tasks: `validateKotlinJsLibsPresent`, `validateDevCliJarPresent`, `validateServerJarIsPresent`
   - Throws `GradleException` when artifacts missing
   - `sanityCheck` task orchestrates all validations + `runShallowCheckTests`

2. **vscTasks.gradle.kts** (kotlin-mp)
   - `copyKotlinJsLibsToVsc`: Depends on `compile-js-only`, copies to `kotlin-libs/`
   - `copyUberServerJarToVsc`: Depends on `optimizedJitJarAll`, copies to `server/`
   - Uses `THORG_ROOT` env variable for destination paths
   - Pattern: dependsOn build task, validate source, copy to dest

3. **build.gradle.kts** (thorg-vscode)
   - Has `copyKotlinArtifacts` task that invokes both kotlin-mp copy tasks
   - Contains `validateServerJarIsPresent` (should move to sanityCheck.gradle.kts)
   - Test infrastructure already exists (`registerVitestTask` helper)

4. **DevCliCacher.ts**
   - Runtime caching: copies original JAR to `.dev_out/` on first test run
   - Original path: `kotlin-mp/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar`
   - Cached path: `.dev_out/thorgDevCli-uberJar.jar`
   - Version hardcoded: `1.0.0` (see `@AnchorPoint("anchor_point.IPhsdFr5ZSImVKD8zvOWkiIS")`)

5. **thorgDevCli/build.gradle.kts** (kotlin-mp)
   - `shadowJar` task produces uberJar
   - Version: `1.0.0` (documented to sync with anchor point)
   - `build` task depends on `shadowJar`

### Design Decisions Made

1. **Exec over GradleBuild**: Simpler, matches existing patterns, easier to debug
2. **Keep DevCliCacher.ts**: Non-breaking, serves as fallback
3. **Single file for sanity check**: Keep logic in sanityCheck.gradle.kts
4. **Version handling**: Use literal `1.0.0` like existing code, rely on anchor point for sync

### Patterns to Follow

From `copyUberServerJarToVsc`:
```kotlin
tasks.register("copyUberServerJarToVsc") {
  dependsOn(":kotlin-jvm:thorgServer:optimizedJitJarAll")
  doLast {
    // Derive paths from THORG_ROOT
    // Validate source exists
    // Copy with rename
  }
}
```

For DevCli:
```kotlin
tasks.register("copyDevCliJarToVsc") {
  dependsOn(":kotlin-jvm:thorgDevCli:shadowJar")
  doLast {
    val source = File(project.projectDir, "kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar")
    val dest = File(THORG_ROOT_FOR_VSC, "source/app/thorg-vscode/.dev_out/thorgDevCli-uberJar.jar")
    // validate, mkdir, copy
  }
}
```

### Potential Gotchas

1. **Configuration cache**: Must capture paths at configuration time, not execution time
2. **Windows gradle wrapper**: Use `gradleWrapperCmd()` helper (already exists)
3. **THORG_ROOT**: Required env variable, existing tasks already validate this
4. **Working directory**: Cross-project exec needs `workingDir = file("../../libraries/kotlin-mp")`

### Questions Resolved

- Q: Should we refactor validateServerJarIsPresent to sanityCheck.gradle.kts?
  A: No, leave it in build.gradle.kts for now. It's used by `testWithoutLoad` task. Can be refactored later.

- Q: How to handle version in DevCli JAR name?
  A: Hardcode `1.0.0` like TestPathFinder.ts does. Sync via anchor point if version changes.
