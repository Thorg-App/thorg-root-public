# UPDATED IMPLEMENTATION PLAN: AsgardEnvironment.filePathRoots Respect SimplifiedOS

## Feedback Response Summary

| Feedback Item | Decision | Rationale |
|---------------|----------|-----------|
| **[BLOCKING] Incomplete build.gradle.kts** | ACCEPTED - with YAGNI simplification | Added explicit iosMain source set configuration. iOS/JS are stub implementations. |
| **[BLOCKING] Incorrect lazy comment** | ACCEPTED | Removed `by lazy` - direct initialization is correct. |
| **[MAJOR] iOS /tmp assumption** | REJECTED (YAGNI) | iOS implementation is a stub that throws - fail-fast design if accidentally called. |
| **[MAJOR] JS implementation confusing** | REJECTED (YAGNI) | JS implementation is a stub that throws - fail-fast design if accidentally called. |
| **[MAJOR] Missing iOS/JS tests** | REJECTED (YAGNI) | No real iOS/JS implementations = no tests needed. Stubs are self-documenting. |
| **[MAJOR] SimplifiedOS context note** | ACCEPTED | Added context note explaining the situation. |
| **[MINOR] Test naming** | ACCEPTED | Using `AsgardEnvironment__FilePathRoots__Unixy__IntegTest` pattern. |
| **[MINOR] Windows path assertion** | ACCEPTED | Using `shouldMatch Regex("^[A-Za-z]:[/\\\\].*")`. |

---

## Executive Summary

Make `AsgardEnvironment.filePathRoots` return the correct tmp directory based on the operating system:
- Unixy systems (Linux, macOS): `/tmp`
- Windows: `System.getProperty("java.io.tmpdir")` (normalized)
- iOS/JS: Stub implementations that throw (fail-fast if accidentally called)

## Critical Design Decision: JVM-Only Implementation (YAGNI)

**Rationale:**
1. `asgardBuildConfig` is an **included build** primarily used during Gradle build configuration
2. `AsgardEnvironment.filePathRoots` is accessed at **JVM runtime** (thorg-server)
3. iOS/JS targets exist for **API compatibility** but `filePathRoots` is not accessed from those contexts
4. Creating full iOS/JS implementations adds complexity without value (YAGNI violation)

**Simplified Approach:**
- Real implementation only for JVM (with OS detection)
- iOS/JS provide **stub implementations** that throw errors (fail-fast design)
- Clear error messages guide developers if this assumption is ever violated

---

## Implementation Plan

### Step 1: Create Platform-Specific Tmp Dir Function

**File:** `asgardIncludedBuild/asgardBuildConfig/src/commonMain/kotlin/com/asgard/platform/TmpDirRoot.kt`
```kotlin
package com.asgard.platform

/**
 * Returns the platform-appropriate tmp directory root path.
 *
 * Currently only JVM is fully implemented. iOS and JS provide stubs
 * because asgardBuildConfig's filePathRoots is only accessed from JVM context
 * (thorg-server). The iOS/JS targets exist for API compatibility with
 * dependent modules.
 */
expect fun getTmpDirRoot(): String
```

**File:** `asgardIncludedBuild/asgardBuildConfig/src/jvmMain/kotlin/com/asgard/platform/TmpDirRoot.jvm.kt`
```kotlin
package com.asgard.platform

import java.util.Locale

actual fun getTmpDirRoot(): String {
  val osName = System.getProperty("os.name")?.lowercase(Locale.ROOT)
    ?: error("Operating system property [os.name] not found")

  return if (osName.contains("win")) {
    // Windows: use java.io.tmpdir which respects Windows environment
    System.getProperty("java.io.tmpdir")
      ?.trimEnd('\\', '/')  // Normalize trailing slashes
      ?: error("System property [java.io.tmpdir] not found")
  } else {
    // Unixy systems (Linux, macOS): /tmp
    "/tmp"
  }
}
```

**File:** `asgardIncludedBuild/asgardBuildConfig/src/iosMain/kotlin/com/asgard/platform/TmpDirRoot.ios.kt`
```kotlin
package com.asgard.platform

actual fun getTmpDirRoot(): String {
  // iOS stub: asgardBuildConfig's filePathRoots is only used in JVM context.
  // If this is called, it indicates an architectural issue that should be addressed.
  error("getTmpDirRoot() is not implemented for iOS. " +
    "asgardBuildConfig.filePathRoots should only be accessed from JVM context.")
}
```

**File:** `asgardIncludedBuild/asgardBuildConfig/src/jsMain/kotlin/com/asgard/platform/TmpDirRoot.js.kt`
```kotlin
package com.asgard.platform

actual fun getTmpDirRoot(): String {
  // JS stub: asgardBuildConfig's filePathRoots is only used in JVM context.
  // If this is called, it indicates an architectural issue that should be addressed.
  error("getTmpDirRoot() is not implemented for JS. " +
    "asgardBuildConfig.filePathRoots should only be accessed from JVM context.")
}
```

### Step 2: Update build.gradle.kts for iOS Source Sets

**File:** `asgardIncludedBuild/asgardBuildConfig/asgardBuildConfig.build.gradle.kts`

Add iOS shared source set configuration:
```kotlin
kotlin {
    // ... existing target declarations ...

    sourceSets {
        val commonMain by getting

        val jvmTest by getting {
            dependencies {
                implementation("io.kotest:kotest-framework-engine:${kotestVersion}")
                implementation("io.kotest:kotest-assertions-core:${kotestVersion}")
            }
        }

        // Add iOS shared source set when iOS is included
        if (isIosIncluded) {
            val iosMain by creating {
                dependsOn(commonMain)
            }
            val iosX64Main by getting { dependsOn(iosMain) }
            val iosArm64Main by getting { dependsOn(iosMain) }
            val iosSimulatorArm64Main by getting { dependsOn(iosMain) }
        }
    }
}
```

### Step 3: Update AsgardEnvironment

**File:** `asgardIncludedBuild/asgardBuildConfig/src/commonMain/kotlin/com/asgard/AsgardEnvironment.kt`

Add import and change filePathRoots initialization:
```kotlin
import com.asgard.platform.getTmpDirRoot

// ...

val filePathRoots: FilePathRoots =
  FilePathRoots(
    tmpDirRoot = getTmpDirRoot(),
  )
```

### Step 4: Create Test Helper and Integration Tests

**File:** `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/test/IntegTestConfig.kt`
```kotlin
package com.asgard.test

import java.util.Locale

object IntegTestConfig {
  private val isIntegTestEnabled: Boolean =
    System.getenv("ASGARD_RUN_INTEG_TESTS")?.toBoolean() ?: false

  private val currentOS: String by lazy {
    System.getProperty("os.name")?.lowercase(Locale.ROOT) ?: ""
  }

  val isWindows: Boolean get() = currentOS.contains("win")
  val isUnixy: Boolean get() = !isWindows

  fun isEnabledForWindows(): Boolean = isIntegTestEnabled && isWindows
  fun isEnabledForUnixy(): Boolean = isIntegTestEnabled && isUnixy
}
```

**File:** `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/AsgardEnvironment__FilePathRoots__Unixy__IntegTest.kt`
```kotlin
package com.asgard

import com.asgard.test.IntegTestConfig
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class AsgardEnvironment__FilePathRoots__Unixy__IntegTest : DescribeSpec({

  describe("filePathRoots on Unixy systems").config(
    enabled = IntegTestConfig.isEnabledForUnixy()
  ) {
    it("should return /tmp as tmpDirRoot") {
      AsgardEnvironment.filePathRoots.tmpDirRoot shouldBe "/tmp"
    }
  }
})
```

**File:** `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/AsgardEnvironment__FilePathRoots__Windows__IntegTest.kt`
```kotlin
package com.asgard

import com.asgard.test.IntegTestConfig
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldMatch
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class AsgardEnvironment__FilePathRoots__Windows__IntegTest : DescribeSpec({

  describe("filePathRoots on Windows").config(
    enabled = IntegTestConfig.isEnabledForWindows()
  ) {
    it("should return Windows temp directory (not /tmp)") {
      val tmpDir = AsgardEnvironment.filePathRoots.tmpDirRoot

      tmpDir shouldNotBe "/tmp"
      tmpDir shouldMatch Regex("^[A-Za-z]:[/\\\\].*")
    }

    it("should match java.io.tmpdir system property (normalized)") {
      val expectedTmpDir = System.getProperty("java.io.tmpdir")?.trimEnd('\\', '/')
      AsgardEnvironment.filePathRoots.tmpDirRoot shouldBe expectedTmpDir
    }
  }
})
```

### Step 5: Update Original Test

**File:** `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/AsgardEnvironmentTest.kt`
```kotlin
package com.asgard

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotBeBlank

class AsgardEnvironmentTest : DescribeSpec({

  describe("code coverage") {
    it("constructor") {
      AsgardEnvironment() shouldNotBe null
    }
  }

  describe("filePathRoots") {
    it("should return non-blank tmpDirRoot") {
      AsgardEnvironment.filePathRoots.tmpDirRoot.shouldNotBeBlank()
    }
  }
})
```

---

## File Summary

### New Files to Create:
1. `asgardIncludedBuild/asgardBuildConfig/src/commonMain/kotlin/com/asgard/platform/TmpDirRoot.kt`
2. `asgardIncludedBuild/asgardBuildConfig/src/jvmMain/kotlin/com/asgard/platform/TmpDirRoot.jvm.kt`
3. `asgardIncludedBuild/asgardBuildConfig/src/iosMain/kotlin/com/asgard/platform/TmpDirRoot.ios.kt`
4. `asgardIncludedBuild/asgardBuildConfig/src/jsMain/kotlin/com/asgard/platform/TmpDirRoot.js.kt`
5. `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/test/IntegTestConfig.kt`
6. `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/AsgardEnvironment__FilePathRoots__Unixy__IntegTest.kt`
7. `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/AsgardEnvironment__FilePathRoots__Windows__IntegTest.kt`

### Files to Modify:
1. `asgardIncludedBuild/asgardBuildConfig/asgardBuildConfig.build.gradle.kts`
2. `asgardIncludedBuild/asgardBuildConfig/src/commonMain/kotlin/com/asgard/AsgardEnvironment.kt`
3. `asgardIncludedBuild/asgardBuildConfig/src/jvmTest/kotlin/com/asgard/AsgardEnvironmentTest.kt`

### Directories to Create:
1. `asgardIncludedBuild/asgardBuildConfig/src/commonMain/kotlin/com/asgard/platform/`
2. `asgardIncludedBuild/asgardBuildConfig/src/jvmMain/kotlin/com/asgard/platform/`
3. `asgardIncludedBuild/asgardBuildConfig/src/iosMain/kotlin/com/asgard/platform/`
4. `asgardIncludedBuild/asgardBuildConfig/src/jsMain/kotlin/com/asgard/platform/`

---

## Context Note: SimplifiedOS in asgardCore

`SimplifiedOS` in `asgardCore` currently only has a JVM implementation because:
1. `asgardCore` uses `buildlogic.kotlin-multiplatform` which does NOT include JS targets
2. `SimplifiedOS` is not used in iOS-specific code paths

This plan creates a **separate, self-contained** OS detection mechanism in `asgardBuildConfig` because:
- `asgardBuildConfig` is an included build and CANNOT depend on `asgardCore` (would create circular dependency)
- The logic is simple and stable (checking `os.name` property)
- The duplication is minimal and justified by architectural constraints

---

## Testing Strategy

1. **Unit Test (any platform):** `AsgardEnvironmentTest` - verifies `filePathRoots.tmpDirRoot` is non-blank
2. **Unixy Integration Test:** `AsgardEnvironment__FilePathRoots__Unixy__IntegTest` - runs only on Linux/macOS with `ASGARD_RUN_INTEG_TESTS=true`
3. **Windows Integration Test:** `AsgardEnvironment__FilePathRoots__Windows__IntegTest` - runs only on Windows with `ASGARD_RUN_INTEG_TESTS=true`

---

## Status: READY_FOR_IMPLEMENTATION
