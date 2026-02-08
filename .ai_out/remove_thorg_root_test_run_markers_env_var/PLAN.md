# Implementation Plan: Remove `THORG_ROOT_TEST_RUN_MARKERS` Environment Variable

## Executive Summary

This refactoring removes the `THORG_ROOT_TEST_RUN_MARKERS` shell environment variable and internalizes its definition within Gradle. The key challenge is that Kotlin test code (specifically `TestRanMarkerAdder`) needs to receive this path at runtime. The solution is to have Gradle set the environment variable for the test JVM processes, rather than requiring it to be set externally.

---

## Current State Analysis

### Files Using `THORG_ROOT_TEST_RUN_MARKERS`

1. **Shell Environment Definition** (`shell/env/modules/2_environment_variables.sh:37`):
   ```sh
   export THORG_ROOT_TEST_RUN_MARKERS="${THORG_ROOT_OUT:?}/test_run_markers"
   ```

2. **Shell Script: Clean** (`shell/scripts/tests_ran_verifier/_clean_verifier_data.sh:5`):
   ```sh
   eai rm -rf "${THORG_ROOT_TEST_RUN_MARKERS:?}"
   ```

3. **Shell Script: Verify** (`shell/scripts/tests_ran_verifier/_verify_tests_ran.sh:9`):
   ```sh
   [[ -z "${THORG_ROOT_TEST_RUN_MARKERS}" ]] && throw "THORG_ROOT_TEST_RUN_MARKERS is not defined"
   ```

4. **Gradle: Verification Task** (`source/libraries/kotlin-mp/thorgKotlinMP.build.gradle.kts:285-286`):
   ```kotlin
   val thorgTestRunMarkers =
     getenv("THORG_ROOT_TEST_RUN_MARKERS")
       ?: throw GradleException("THORG_ROOT_TEST_RUN_MARKERS is not defined.")
   ```

5. **Kotlin: Test Marker Writer** (`source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/testTools/TestRanMarkerAdder.kt:17`):
   ```kotlin
   env("THORG_ROOT_TEST_RUN_MARKERS"),
   ```

---

## Implementation Strategy

The key insight is that Gradle already has `THORG_ROOT` available, so it can derive the test run markers path. Gradle will then:
1. Define the path internally
2. Pass it to test JVM processes via `environment()` configuration
3. Use it in the verification task

### Approach: Gradle Sets Environment Variable for Test JVM

This approach:
- Defines the path in ONE place (Gradle convention plugin)
- Sets the environment variable for test processes only
- Requires shell scripts to derive the path from `THORG_ROOT` directly (since they already have `THORG_ROOT`)

---

## Detailed Changes

### Step 1: Define Path Constant in Build Logic

**File:** `source/libraries/kotlin-mp/build-logic/src/main/kotlin/CommonBuildConfig.kt`

Add a function to compute the test run markers path:

```kotlin
object CommonBuildConfig {
  object Coverage {
    val EXCLUDED_CLASSES = listOf("*Constants*")
  }

  /**
   * Path for test run markers directory.
   * Used to verify that all required tests have actually run during releases.
   *
   * @param thorgRoot The THORG_ROOT directory path
   * @return The absolute path to the test run markers directory
   */
  fun testRunMarkersPath(thorgRoot: String): String = "$thorgRoot/.out/test_run_markers"
}
```

### Step 2: Configure Test Tasks to Set Environment Variable

**File:** `source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform.gradle.kts`

Modify the JVM test configuration to pass the environment variable:

```kotlin
// Add at the top (after existing THORG_ROOT pattern in other files):
val THORG_ROOT = System.getenv("THORG_ROOT")
  ?: throw RuntimeException("Environment variable THORG_ROOT is not set...")

// In the jvm block, modify testRuns["test"].executionTask.configure:
jvm {
  testRuns["test"].executionTask.configure {
    // Existing configuration...
    this.maxHeapSize = maxHeapSizeValue
    useJUnitPlatform()

    // Set environment variable for test JVM so TestRanMarkerAdder can find the path
    environment("THORG_ROOT_TEST_RUN_MARKERS", CommonBuildConfig.testRunMarkersPath(THORG_ROOT))
  }
}
```

### Step 3: Update SingleJvmTestTask.kt

**File:** `source/libraries/kotlin-mp/build-logic/src/main/kotlin/SingleJvmTestTask.kt`

Add the environment variable to the test task configuration:

```kotlin
fun Project.configureSingleJvmTestTask(test: Test) {
  val maxHeapSizeValue = "2g"
  val thorgRoot = System.getenv("THORG_ROOT")
    ?: throw RuntimeException("Environment variable THORG_ROOT is not set...")

  test.apply {
    maxHeapSize = maxHeapSizeValue
    useJUnitPlatform()
    outputs.upToDateWhen { false }

    // Set environment variable for test JVM
    environment("THORG_ROOT_TEST_RUN_MARKERS", CommonBuildConfig.testRunMarkersPath(thorgRoot))

    // ... rest of existing configuration
  }
}
```

### Step 4: Update Verification Task in Root Build File

**File:** `source/libraries/kotlin-mp/thorgKotlinMP.build.gradle.kts`

Modify the `verifySelectedKotlinMpProjectsTestsRan` task:

```kotlin
// Use the existing THORG_ROOT val (already defined at line 12-14)
tasks.register("verifySelectedKotlinMpProjectsTestsRan") {
  group = "verification"
  description = "Verifies that all required test markers are present after tests run in release."

  doLast {
    // CHANGED: Derive path internally instead of reading from environment
    val thorgTestRunMarkers = CommonBuildConfig.testRunMarkersPath(THORG_ROOT)

    // ... rest of the task remains the same
  }
}
```

### Step 5: Update Shell Scripts to Derive Path from THORG_ROOT

**File:** `shell/scripts/tests_ran_verifier/_clean_verifier_data.sh`

```sh
# Script to clean out the verifier data. This should run at beginning of release process.
#
# Refer to ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md
main() {
  # Derive path directly from THORG_ROOT (no longer uses separate env var)
  eai rm -rf "${THORG_ROOT:?}/.out/test_run_markers"
}

main "${@}" || exit 1
```

**File:** `shell/scripts/tests_ran_verifier/_verify_tests_ran.sh`

```sh
#!/usr/bin/env bash

# Verifies that all desired test markers have been added.
#
# Refer to ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md for details.
main() {
  [[ -z "${THORG_ROOT}" ]] && throw "THORG_ROOT is not defined"
  # REMOVED: No longer checks for THORG_ROOT_TEST_RUN_MARKERS

  cdi "${THORG_KOTLIN_MP_ROOT:?}"
  eai ./gradlew verifySelectedKotlinMpProjectsTestsRan

  # All markers exist; print success confirmation.
  echo.log "All test run markers verified."
}

main "${@}" || exit 1
```

### Step 6: Remove Environment Variable Definition

**File:** `shell/env/modules/2_environment_variables.sh`

Remove line 37:
```sh
# DELETE THIS LINE:
export THORG_ROOT_TEST_RUN_MARKERS="${THORG_ROOT_OUT:?}/test_run_markers"
```

---

## Implementation Order

1. **Step 1**: Add `testRunMarkersPath()` function to `CommonBuildConfig.kt`
2. **Step 2**: Update `buildlogic.kotlin-multiplatform.gradle.kts` to set env var for tests
3. **Step 3**: Update `SingleJvmTestTask.kt` to set env var for tests
4. **Step 4**: Update `thorgKotlinMP.build.gradle.kts` verification task
5. **Step 5**: Update shell scripts to derive path from `THORG_ROOT`
6. **Step 6**: Remove env var from `2_environment_variables.sh`

This order ensures tests continue working at each step.

---

## Testing Strategy

1. **After Steps 1-4**: Run tests to verify marker files are still created
   ```bash
   ./gradlew asgardCore:jvmTest
   ls -la .out/test_run_markers/asgardCore/
   ```

2. **After Step 5**: Run clean and verify scripts
   ```bash
   ${THORG_ROOT}/shell/scripts/tests_ran_verifier/_clean_verifier_data.sh
   # Run tests
   ${THORG_ROOT}/shell/scripts/tests_ran_verifier/_verify_tests_ran.sh
   ```

3. **After Step 6**: Full verification that everything works without the env var
   ```bash
   unset THORG_ROOT_TEST_RUN_MARKERS
   ./gradlew jvmTest
   ./gradlew verifySelectedKotlinMpProjectsTestsRan
   ```

---

## Potential Challenges

1. **Build Logic Class Visibility**: The `CommonBuildConfig` class from `build-logic` needs to be accessible from the root `thorgKotlinMP.build.gradle.kts`. This should work because build-logic applies convention plugins that make their classes available.

2. **IntelliJ Test Runner**: When running tests from IntelliJ (not via Gradle), the environment variable might not be set. However, since `THORG_ROOT` is typically set in the shell environment, IntelliJ should inherit it, and the test tasks configured via build-logic should still set the derived env var.

3. **Alternative: Keep Kotlin Code Unchanged**: If there are issues with Gradle setting the env var, an alternative is to modify `TestRanMarkerAdder.kt` to derive the path from `THORG_ROOT` directly. However, this is less clean since it duplicates the path logic in Kotlin.

---

## Critical Files for Implementation

- `source/libraries/kotlin-mp/build-logic/src/main/kotlin/CommonBuildConfig.kt` - Central location for path constant
- `source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform.gradle.kts` - Test task configuration for KMP projects
- `source/libraries/kotlin-mp/build-logic/src/main/kotlin/SingleJvmTestTask.kt` - Single test task configuration
- `source/libraries/kotlin-mp/thorgKotlinMP.build.gradle.kts` - Verification task
- `shell/env/modules/2_environment_variables.sh` - Environment variable to remove
