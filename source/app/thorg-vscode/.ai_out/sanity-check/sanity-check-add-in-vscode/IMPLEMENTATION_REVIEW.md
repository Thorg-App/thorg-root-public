# Implementation Review: Sanity Check for thorg-vscode

## Summary

The implementation creates a sanity check mechanism for thorg-vscode that validates the development environment is properly configured. The implementation follows the plan's Gradle-first architecture with thin shell wrappers.

**Overall Assessment:** The implementation is well-structured and functional. However, there is one IMPORTANT issue that needs fixing - an invalid error message referencing a non-existent script.

## Test Execution Result

The sanity check was executed successfully:
- All validation tasks passed (server JAR, Kotlin JS libs, DevCli JAR)
- Shallow check integration tests ran and passed (5 tests in ~2 seconds)
- Total runtime: ~4 seconds (meeting the "run QUICKLY" requirement)

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

### 1. Invalid Resolution Command in `validateDevCliJarPresent` Error Message

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/build.gradle.kts`
**Lines:** 716-720

**Problem:** The error message references `./copy_dev_cli_to_vsc.sh` which does not exist:

```kotlin
|Resolution: Run [./copy_dev_cli_to_vsc.sh] to copy the DevCli JAR
```

**Evidence:** Glob search for `copy_dev_cli_to_vsc.sh` returns no files anywhere in the repository.

**Impact:** When a developer encounters this error, they will try to run a non-existent script, leading to confusion.

**Correct Resolution:**
The DevCli JAR is built via kotlin-mp's shadowJar task and then copied by the `DevCliCacher` class at runtime. The proper resolution would be:

```kotlin
|Resolution: Build the DevCli JAR by running:
|  cd ${projectRoot}/../../../libraries/kotlin-mp && ./gradlew :kotlin-jvm:thorgDevCli:shadowJar
|
|Then copy it:
|  mkdir -p .dev_out && cp ../../libraries/kotlin-mp/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar .dev_out/thorgDevCli-uberJar.jar
```

Or even better - create a Gradle task that does this (similar to `copyKotlinArtifacts`).

---

## Suggestions

### 1. Add Gradle Task to Build and Copy DevCli JAR

Consider adding a task that can build and copy the DevCli JAR automatically:

```kotlin
tasks.register<Exec>("buildAndCopyDevCliJar") {
    description = "Builds and copies thorgDevCli uberJar to .dev_out"
    group = "build"

    val kotlinMpRoot = file("../../libraries/kotlin-mp")
    workingDir = kotlinMpRoot
    commandLine(gradleWrapperCmd(), ":kotlin-jvm:thorgDevCli:shadowJar")

    doLast {
        val sourceJar = file("$kotlinMpRoot/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar")
        val targetDir = file(".dev_out")
        targetDir.mkdirs()
        project.copy {
            from(sourceJar)
            into(targetDir)
            rename { "thorgDevCli-uberJar.jar" }
        }
    }
}
```

Then update the error message to reference this task.

### 2. Minor: Consider Cross-Platform Path Consistency

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/sanity_check.ps1`

The PowerShell wrapper uses `node gradle.js sanityCheck` while the bash wrapper uses `./gradlew sanityCheck`. This is intentional (following the pattern established by `build.ps1`) but worth noting for consistency awareness.

### 3. Minor: Plan Review Recommendation Not Followed

The PLAN_REVIEW recommended using `--include` pattern instead of positional filter for vitest to fail explicitly if the test file is renamed/deleted:

```json
"integtest:sanity": "vitest run -c thorg-core-ts/vitest.integtest.config.mts --include '**/ThorgServerClient.shallowcheck.integtest.ts'"
```

The implementation uses positional filter `shallowcheck` instead. According to IMPLEMENTOR__PUBLIC.md, this was because `--include` is not supported in the current vitest version. This is acceptable given the technical constraint.

---

## Documentation Updates Needed

None required. The IMPLEMENTOR__PUBLIC.md provides adequate documentation.

---

## Requirements Checklist

| Requirement | Status | Notes |
|-------------|--------|-------|
| SANITY check test for basic functionality | PASS | Shallow check tests verify server client operations |
| Call client with basic search functionality | PASS | Tests include searchNotes, ping, getGraphVisualizationData |
| `./copy_thorg_server_to_vsc.sh` functionality ensured | PASS | `validateServerJarIsPresent` checks for server JAR |
| `./copy_kotlin_js_libs_to_vsc.sh` functionality ensured | PASS | `validateKotlinJsLibsPresent` checks for Kotlin JS libs |
| `.dev_out/thorgDevCli-uberJar.jar` availability | PASS | `validateDevCliJarPresent` checks for DevCli JAR |
| Implementation in GRADLE | PASS | All logic in `build.gradle.kts`, thin shell wrappers |
| Must run QUICKLY | PASS | ~4-5 seconds total execution time |
| Cross-platform support | PASS | Bash and PowerShell wrappers provided |

---

## Code Quality Assessment

| Aspect | Rating | Notes |
|--------|--------|-------|
| DRY | Good | No duplication in tasks; follows existing task patterns |
| SRP | Good | Each validation task has single responsibility |
| Error Messages | Needs Fix | DevCli error message references non-existent script |
| Documentation | Good | Tasks have clear descriptions; shell scripts have comments |
| Performance | Excellent | ~4-5 seconds total execution |

---

## Verdict

**APPROVED WITH MINOR REVISIONS**

The implementation is fundamentally sound and meets all requirements. The single IMPORTANT issue (invalid error message) should be fixed before merging:

**Required Fix:**
- Update the error message in `validateDevCliJarPresent` to provide a valid resolution command

**Recommended:**
- Consider adding a `buildAndCopyDevCliJar` Gradle task for convenience
