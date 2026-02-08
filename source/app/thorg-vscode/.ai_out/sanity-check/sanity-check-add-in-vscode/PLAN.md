# Sanity Check Implementation Plan for thorg-vscode

## 1. Problem Understanding

### Goal
Create a sanity check mechanism for thorg-vscode that validates the development environment is properly configured before running full test suites. This provides fast feedback when critical artifacts are missing or misconfigured.

### Requirements
1. Validate Kotlin artifacts are present:
   - Server JAR (`server/thorgServer.jar`)
   - Kotlin JS libs (`kotlin-libs/thorgCoreShared/`, `kotlin-libs/thorgCoreNodeJS/`)
2. Ensure DevCli JAR is available for integration tests (`.dev_out/thorgDevCli-uberJar.jar`)
3. Run basic search functionality tests (shallow check tests)
4. Cross-platform support (Windows, macOS, Linux)
5. Fast execution (sanity checks should be quick)

### Constraints
- Strong preference for Gradle-based implementation with thin shell wrappers
- Must not duplicate existing test logic
- Must provide clear, actionable error messages
- Should leverage existing infrastructure where possible

### Assumptions
- Gradle is available and properly configured in the project
- Node.js and npm are available for running vitest tests
- The kotlin-mp project can be accessed via relative paths from thorg-vscode

## 2. High-Level Architecture

### Component Overview

```
sanity_check.sh (Linux/Mac)  ─┐
                              ├──> Gradle: sanityCheck task ──> Validation + Tests
sanity_check.ps1 (Windows)  ──┘
```

### Gradle Task Hierarchy

```
sanityCheck
├── validateServerJarIsPresent (existing task)
├── validateKotlinJsLibsPresent (new task)
├── validateDevCliJarPresent (new task - builds if missing)
└── runShallowCheckTests (new task - runs shallow check tests via npm)
```

### Data Flow

1. Shell wrapper invokes `./gradlew sanityCheck`
2. Gradle orchestrates validation tasks in order:
   - First: artifact presence checks (fail-fast)
   - Last: shallow functional tests
3. Each task provides clear success/failure output
4. Exit codes propagate back through shell wrapper

## 3. Implementation Phases

### Phase 1: Artifact Validation Tasks in Gradle

**Goal:** Create Gradle tasks that validate presence of required artifacts.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/build.gradle.kts`

**Key Steps:**

1. **Add `validateKotlinJsLibsPresent` task:**
   - Check for `kotlin-libs/thorgCoreShared/package.json`
   - Check for `kotlin-libs/thorgCoreNodeJS/package.json`
   - Check for `kotlin-libs/thorgCoreShared/kotlin/` directory
   - Check for `kotlin-libs/thorgCoreNodeJS/kotlin/` directory
   - Provide clear error message with remediation (run `./copy_kotlin_js_libs_to_vsc.sh` or Gradle task)

2. **Add `ensureDevCliJarPresent` task:**
   - Check for `.dev_out/thorgDevCli-uberJar.jar`
   - If missing, trigger kotlin-mp's shadowJar build for thorgDevCli
   - Copy from build location to `.dev_out/`
   - This differs from other validation tasks - it actively builds if missing

**Dependencies:** None (uses existing Gradle infrastructure)

**Verification:**
- Run `./gradlew validateKotlinJsLibsPresent` - should fail if libs missing
- Run `./gradlew ensureDevCliJarPresent` - should build and copy if missing

### Phase 2: Shallow Check Test Runner Task

**Goal:** Create a Gradle task that runs the existing shallow check integration tests.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/build.gradle.kts`

**Key Steps:**

1. **Add npm script for shallow check tests:**
   - Add to `package.json`: `"integtest:sanity": "vitest run -c thorg-core-ts/vitest.integtest.config.mts --testNamePattern='shallowcheck'"`
   - This uses vitest's `--testNamePattern` to filter only shallow check tests

2. **Add `runShallowCheckTests` Gradle task:**
   - Execute: `npm run integtest:sanity`
   - Must run AFTER artifact validation tasks
   - Handles both unit test and integration test scenarios

**Dependencies:**
- Must run after `validateServerJarIsPresent`
- Must run after `validateKotlinJsLibsPresent`
- Must run after `ensureDevCliJarPresent`

**Verification:**
- Run `./gradlew runShallowCheckTests` directly
- Verify it only runs shallow check tests, not full integration suite

### Phase 3: Aggregate Sanity Check Task

**Goal:** Create a single entry point task that orchestrates all validations.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/build.gradle.kts`

**Key Steps:**

1. **Create `sanityCheck` task:**
   ```kotlin
   tasks.register("sanityCheck") {
       description = "Runs sanity checks to validate development environment"
       group = "verification"

       dependsOn("validateServerJarIsPresent")
       dependsOn("validateKotlinJsLibsPresent")
       dependsOn("ensureDevCliJarPresent")
       dependsOn("runShallowCheckTests")

       // Enforce order
       tasks.named("runShallowCheckTests").get().mustRunAfter(
           "validateServerJarIsPresent",
           "validateKotlinJsLibsPresent",
           "ensureDevCliJarPresent"
       )
   }
   ```

2. **Add npm script alias:**
   - Add to `package.json`: `"sanity": "node gradle.js sanityCheck"`
   - Allows running via `npm run sanity`

**Dependencies:** All validation tasks from Phase 1 and Phase 2

**Verification:**
- Run `./gradlew sanityCheck` - should execute all checks in order
- Missing artifact should cause early failure with clear message

### Phase 4: Shell Wrappers

**Goal:** Create thin shell wrappers for cross-platform support.

**Files to create:**
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/sanity_check.sh`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/sanity_check.ps1`

**Key Steps:**

1. **Create `sanity_check.sh`:**
   ```bash
   #!/usr/bin/env bash
   # Sanity check for thorg-vscode development environment
   set -e

   SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
   cd "$SCRIPT_DIR"

   echo "Running sanity check..."
   ./gradlew sanityCheck "$@"
   ```

2. **Create `sanity_check.ps1`:**
   ```powershell
   #!/usr/bin/env pwsh
   $ErrorActionPreference = "Stop"

   Push-Location $PSScriptRoot
   try {
       Write-Host "Running sanity check..." -ForegroundColor Cyan
       & node gradle.js sanityCheck @args
       if ($LASTEXITCODE -ne 0) {
           throw "Sanity check failed"
       }
   } finally {
       Pop-Location
   }
   ```

**Dependencies:** Phase 3 (sanityCheck task must exist)

**Verification:**
- Run `./sanity_check.sh` on Linux/Mac
- Run `.\sanity_check.ps1` on Windows

## 4. Technical Considerations

### DevCli JAR Build Strategy

The DevCli JAR requires special handling because:
1. It's built by kotlin-mp's shadowJar task
2. The cached location (`.dev_out/`) differs from build location
3. Tests rely on `DevCliCacher` which handles the caching at runtime

**Approach:**
- Gradle task builds shadowJar if source exists and target is missing
- Copy from `kotlin-mp/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar`
- To `.dev_out/thorgDevCli-uberJar.jar`
- If kotlin-mp build fails, provide clear message

```kotlin
tasks.register("ensureDevCliJarPresent") {
    description = "Ensures thorgDevCli uberJar is available for integration tests"
    group = "verification"

    val devOutDir = File(projectDir, ".dev_out")
    val targetJar = File(devOutDir, "thorgDevCli-uberJar.jar")

    doLast {
        if (targetJar.exists()) {
            println("DevCli JAR already present at [${targetJar.absolutePath}]")
            return@doLast
        }

        // Build and copy
        val kotlinMpRoot = File(projectDir, "../../libraries/kotlin-mp")
        val sourceJar = File(kotlinMpRoot, "kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar")

        // Trigger build
        exec {
            workingDir = kotlinMpRoot
            commandLine(gradleWrapperCmd(), ":kotlin-jvm:thorgDevCli:shadowJar")
        }

        // Copy to .dev_out
        devOutDir.mkdirs()
        project.copy {
            from(sourceJar)
            into(devOutDir)
            rename { "thorgDevCli-uberJar.jar" }
        }
        println("DevCli JAR copied to [${targetJar.absolutePath}]")
    }
}
```

### Test Pattern Filtering

Using vitest's `--testNamePattern` with the describe block name:
- Pattern: `shallowcheck` (case-insensitive by default)
- Matches: `ThorgServerClient.shallowcheck.integtest`
- This is efficient - vitest skips non-matching tests early

### Error Message Format

All validation failures should follow this pattern:
```
Error: [Description of what's missing]
Resolution: [Exact command to fix the issue]
```

Example:
```
Error: Kotlin JS libs not found at [kotlin-libs/thorgCoreShared]
Resolution: Run [./gradlew copyKotlinArtifacts] or [./copy_kotlin_js_libs_to_vsc.sh]
```

### Performance Considerations

- Artifact validation is file-system checks only (milliseconds)
- DevCli build (if needed) adds ~10-30 seconds
- Shallow check tests target ~10 seconds
- Total expected time: 15-45 seconds depending on cache state

## 5. Testing Strategy

### Manual Testing

1. **Clean state test:**
   - Run `./gradlew cleanKotlinArtifactsInVsc`
   - Run `rm -rf .dev_out/`
   - Run `./sanity_check.sh` - should fail on artifact validation

2. **Partial state test:**
   - Copy only server JAR
   - Run `./sanity_check.sh` - should fail on Kotlin JS libs

3. **Full state test:**
   - Run `./gradlew copyKotlinArtifacts`
   - Run `./sanity_check.sh` - should pass all validations

4. **Cross-platform test:**
   - Run `.\sanity_check.ps1` on Windows
   - Verify same behavior as Linux/Mac

### Automated Testing

The sanity check itself IS a test, but we should verify:
- Each validation task can be run independently
- Error messages are clear and actionable
- Exit codes are correct (0 for success, non-zero for failure)

## 6. Open Questions / Decisions Needed

### Q1: Should sanityCheck auto-fix missing artifacts?

**Current plan:** Only `ensureDevCliJarPresent` auto-builds. Other artifacts require manual action.

**Rationale:** Server JAR and Kotlin JS libs involve larger builds. Auto-building could mask issues where the developer forgot to update after Kotlin changes.

**Alternative:** Could add an `--auto-fix` flag to trigger `copyKotlinArtifacts`.

### Q2: Should sanityCheck be part of the pre-commit hook?

**Recommendation:** No. Sanity check is for manual developer verification, not CI enforcement. Full tests handle CI.

### Q3: npm install dependency?

**Consideration:** Should sanityCheck verify/run `npm install` first?

**Recommendation:** No. Keep sanityCheck focused on artifact validation. If npm dependencies are missing, the test runner will fail with a clear npm error.

## 7. File Summary

### Files to Create

| File | Purpose |
|------|---------|
| `sanity_check.sh` | Bash wrapper for Linux/Mac |
| `sanity_check.ps1` | PowerShell wrapper for Windows |

### Files to Modify

| File | Changes |
|------|---------|
| `build.gradle.kts` | Add validation tasks and sanityCheck aggregate task |
| `package.json` | Add `integtest:sanity` and `sanity` npm scripts |

### Existing Files Referenced

| File | Purpose |
|------|---------|
| `ThorgServerClient.shallowcheck.integtest.ts` | Existing shallow check tests to run |
| `gradle-includes/vscTasks.gradle.kts` | Reference for artifact copy patterns |
| `DevCliCacher.ts` | Reference for DevCli JAR paths |
| `TestPathFinder.ts` | Reference for path resolution logic |

## 8. Implementation Order

1. Add npm script `integtest:sanity` to `package.json`
2. Add `validateKotlinJsLibsPresent` task to `build.gradle.kts`
3. Add `ensureDevCliJarPresent` task to `build.gradle.kts`
4. Add `runShallowCheckTests` task to `build.gradle.kts`
5. Add `sanityCheck` aggregate task to `build.gradle.kts`
6. Add `sanity` npm script to `package.json`
7. Create `sanity_check.sh`
8. Create `sanity_check.ps1`
9. Test on Linux/Mac
10. Test on Windows (if available)
