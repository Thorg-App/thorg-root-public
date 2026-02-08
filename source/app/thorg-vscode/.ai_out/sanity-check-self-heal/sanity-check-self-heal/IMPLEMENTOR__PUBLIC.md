# IMPLEMENTOR__PUBLIC.md - Sanity Check Self-Heal

## Summary

Implemented self-healing capability for sanity check. When artifacts are missing, they are automatically built and copied instead of failing with an error.

## Changes Made

### Phase 1: Added copyDevCliJarToVsc task
**File**: `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts`

- Added new task `copyDevCliJarToVsc` following existing patterns
- Depends on `:kotlin-jvm:thorgDevCli:shadowJar`
- Copies `thorgDevCli-1.0.0-uberJar.jar` to `thorg-vscode/.dev_out/thorgDevCli-uberJar.jar`
- Includes AnchorPoint: `anchor_point.copyDevCliJarToVsc`

### Phase 2: Created self-healing ensure tasks
**File**: `/source/app/thorg-vscode/gradle-includes/sanityCheck.gradle.kts`

New ensure tasks:
- `ensureKotlinJsLibs` - Self-healing replacement for `validateKotlinJsLibsPresent`
- `ensureServerJar` - Self-healing task for server JAR
- `ensureDevCliJar` - Self-healing replacement for `validateDevCliJarPresent`

Each ensure task:
1. Checks if artifact exists
2. If missing, invokes appropriate kotlin-mp task via ProcessBuilder
3. Re-validates after build
4. Fails with clear error if still missing

`sanityCheck` now depends on ensure tasks instead of validate tasks.

### Phase 3: Added testCoreInteg dependency
**File**: `/source/app/thorg-vscode/build.gradle.kts`

- Modified `testCoreInteg` task to depend on `ensureDevCliJar`
- DevCli JAR is now automatically built before integration tests

## Technical Notes

### Configuration Cache Compatibility
- Used `ProcessBuilder` directly instead of Gradle `exec` for configuration cache compatibility
- All paths captured at configuration time as `String` (not `File`) to avoid capturing project state
- Avoided top-level helper functions that would capture script references

### DRY Approach
- ProcessBuilder pattern is inlined in each ensure task (not extracted to helper function)
- This was necessary for configuration cache compatibility
- Some code duplication is acceptable for correct caching behavior

### Backward Compatibility
- Legacy `validateKotlinJsLibsPresent` and `validateDevCliJarPresent` tasks retained
- `validateServerJarIsPresent` in build.gradle.kts unchanged
- Existing scripts and workflows continue to work

## Testing Verified

1. `./gradlew copyDevCliJarToVsc` - Works from kotlin-mp
2. `./gradlew ensureKotlinJsLibs ensureServerJar ensureDevCliJar` - Work from thorg-vscode
3. `./gradlew sanityCheck` - Self-heals missing artifacts and passes
4. `./gradlew testCoreInteg --dry-run` - Shows ensureDevCliJar dependency
5. Configuration cache is stored successfully (no warnings)

## Files Modified

| File | Change |
|------|--------|
| `source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts` | Added copyDevCliJarToVsc task |
| `source/app/thorg-vscode/gradle-includes/sanityCheck.gradle.kts` | Added ensure tasks, updated sanityCheck dependencies |
| `source/app/thorg-vscode/build.gradle.kts` | Added ensureDevCliJar dependency to testCoreInteg |
