# Sanity Check Implementation - PUBLIC

## Status: COMPLETED

## What Was Implemented

A sanity check mechanism for thorg-vscode that validates the development environment is properly configured before running full test suites.

### Files Created

1. **`/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/sanity_check.sh`**
   - Bash wrapper for Linux/Mac
   - Thin wrapper that calls `./gradlew sanityCheck`

2. **`/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/sanity_check.ps1`**
   - PowerShell wrapper for Windows
   - Follows the pattern established by `build.ps1`

### Files Modified

1. **`/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/build.gradle.kts`**
   - Added `validateKotlinJsLibsPresent` task - validates kotlin-libs directory has required files
   - Added `validateDevCliJarPresent` task - validates `.dev_out/thorgDevCli-uberJar.jar` exists
   - Added `runShallowCheckTests` task - runs shallow check tests via vitest
   - Added `sanityCheck` aggregate task - runs all validations + tests

2. **`/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/package.json`**
   - Added `integtest:sanity` npm script for running shallow check tests

## How to Use

### Running Sanity Check

**Linux/Mac:**
```bash
./sanity_check.sh
```

**Windows:**
```powershell
.\sanity_check.ps1
```

**Via Gradle directly:**
```bash
./gradlew sanityCheck
```

### What It Validates

1. **Server JAR present** - `server/thorgServer.jar`
2. **Kotlin JS libs present** - `kotlin-libs/thorgCoreShared/` and `kotlin-libs/thorgCoreNodeJS/`
3. **DevCli JAR present** - `.dev_out/thorgDevCli-uberJar.jar`
4. **Basic server functionality** - Runs shallow check integration tests

### Expected Output (Success)

```
Running sanity check...

> Task :validateKotlinJsLibsPresent
Kotlin JS libs found in [kotlin-libs/]

> Task :validateDevCliJarPresent
DevCli JAR found at [.dev_out/thorgDevCli-uberJar.jar]

> Task :validateServerJarIsPresent
Thorg server JAR found at [server/thorgServer.jar]

> Task :runShallowCheckTests
[vitest test output...]

> Task :sanityCheck

========================================
SANITY CHECK PASSED
========================================

BUILD SUCCESSFUL
```

### Expected Output (Failure Example)

When artifacts are missing:
```
Error: Kotlin JS libs not found. Missing items:
  - kotlin-libs/thorgCoreShared/package.json
  - kotlin-libs/thorgCoreNodeJS/package.json

Resolution: Run [./gradlew copyKotlinArtifacts] or [./copy_kotlin_js_libs_to_vsc.sh]
```

## Design Decisions

1. **Validation-only approach for all tasks** - Tasks validate presence of artifacts but do not auto-build. This keeps sanity check fast (4-5 seconds with cached JARs) and gives developers control.

2. **Used vitest positional filter instead of `--include`** - The `--include` flag is not supported in current vitest version. Used positional filter `shallowcheck` which matches by filename substring.

3. **Included DevCli validation** - Per user requirement, DevCli JAR is validated even though shallow check tests can technically work without it for certain test paths. This ensures the full integration test infrastructure is in place.

4. **Thin shell wrappers** - All logic is in Gradle. Shell wrappers just forward to `./gradlew sanityCheck`.

## Performance

- Artifact validation: ~0.5 seconds (file system checks)
- Shallow check tests: ~3-4 seconds
- **Total expected time: ~4-5 seconds** (with Gradle daemon warm)

## Individual Task Commands

Run individual tasks for debugging:
```bash
./gradlew validateServerJarIsPresent
./gradlew validateKotlinJsLibsPresent
./gradlew validateDevCliJarPresent
./gradlew runShallowCheckTests
```
