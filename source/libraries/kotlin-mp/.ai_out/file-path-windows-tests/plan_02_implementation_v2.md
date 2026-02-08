# Implementation Plan - FilePath Windows Tests (v2 - Revised)

## Revision Summary
- Fixed test count: 6 Unix tests (not 7)
- Reduced Windows test scope: 10-15 core tests (~100 lines)
- Added implementation fixes to scope (name property, removeLeadingSlash)

---

## Part 1: Missing Test Cases for Unix Test File (6 tests)

### File: FilePathImplUnixyIntegTest.kt

#### 1. parent() tests - Add 1 test
```kotlin
it("WHEN path has trailing slash THEN returns parent without trailing slash") {
  val path = "/tmp/foo/"
  val filePath = filePath(path)
  val result = filePath.parent()
  result!!.absoluteNormalizedPathStr shouldBe "/tmp"
}
```

#### 2. name() tests - Add 2 tests
```kotlin
it("WHEN path is relative without directory THEN returns file name") {
  val filePath = filePath("foo.txt")
  filePath.name shouldBe "foo.txt"
}

it("WHEN path has multiple consecutive dots THEN returns name with dots") {
  val filePath = filePath("/tmp/file...txt")
  filePath.name shouldBe "file...txt"
}
```

#### 3. stripOutermostExtension() tests - Add 2 tests
```kotlin
it("WHEN path is /tmp/file..txt THEN stripOutermostExtension returns /tmp/file.") {
  filePath("/tmp/file..txt").stripOutermostExtension().absoluteNormalizedPathStr shouldBe "/tmp/file."
}

it("WHEN directory has dot but filename does not THEN returns path unchanged") {
  filePath("/tmp.dir/file").stripOutermostExtension().absoluteNormalizedPathStr shouldBe "/tmp.dir/file"
}
```

#### 4. resolveStrictlyPrefixed() tests - Add 1 test
```kotlin
it("WHEN subPath contains spaces THEN returns path with spaces preserved") {
  val rootPath = filePath("/tmp")
  val result = rootPath.resolveStrictlyPrefixed(filePath("my file.txt"))
  result.absoluteNormalizedPathStr shouldBe "/tmp/my file.txt"
}
```

**Total new Unix tests: 6**

---

## Part 2: Windows Test File (10-15 Core Tests)

### File: FilePathImplWindowsIntegTest.kt
Location: `asgardCore/src/jvmTest/kotlin/com/asgard/core/file/impl/FilePathImplWindowsIntegTest.kt`

### Core Test Categories (~100 lines total)

```kotlin
package com.asgard.core.file.impl

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import java.nio.file.Files
import java.nio.file.Paths

@OptIn(ExperimentalKotest::class)
class FilePathImplWindowsIntegTest : AsgardDescribeSpec({

  describe("FilePathImplWindowsTest").config(isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Windowsy)) {

    // === 1. Root Path Tests (3 tests) ===
    describe("Windows root path tests") {
      it("WHEN path is C:\\ THEN parent is null") {
        filePath("C:\\").parent() shouldBe null
      }

      it("WHEN path is C:\\ THEN name returns C:\\") {
        filePath("C:\\").name shouldBe "C:\\"
      }

      it("WHEN path is C:\\Users THEN parent returns C:\\") {
        filePath("C:\\Users").parent()!!.absoluteNormalizedPathStr shouldBe "C:\\"
      }
    }

    // === 2. Basic Path Operations (4 tests) ===
    describe("basic path operations") {
      it("WHEN path is C:\\temp\\foo.txt THEN name returns foo.txt") {
        filePath("C:\\temp\\foo.txt").name shouldBe "foo.txt"
      }

      it("WHEN path ends with trailing backslash THEN name returns directory name") {
        filePath("C:\\temp\\foo\\").name shouldBe "foo"
      }

      it("WHEN resolving C:\\temp with foo\\bar.txt THEN returns C:\\temp\\foo\\bar.txt") {
        val rootPath = filePath("C:\\temp")
        val result = rootPath.resolveStrictlyPrefixed(filePath("foo\\bar.txt"))
        result.absoluteNormalizedPathStr shouldBe "C:\\temp\\foo\\bar.txt"
      }

      it("WHEN path is C:\\temp\\foo.txt relativeTo C:\\temp THEN returns foo.txt") {
        val filePath = filePath("C:\\temp\\foo.txt")
        val result = filePath.relativeTo(filePath("C:\\temp"))
        result.relativeNormalizedPathStr shouldBe "foo.txt"
      }
    }

    // === 3. Path Normalization (2 tests) ===
    describe("path normalization") {
      it("WHEN path uses forward slashes THEN normalizes to backslashes") {
        filePath("C:/temp/foo.txt").absoluteNormalizedPathStr shouldBe "C:\\temp\\foo.txt"
      }

      it("WHEN path has .. navigation THEN normalizes correctly") {
        filePath("C:\\temp\\foo\\..\\bar.txt").absoluteNormalizedPathStr shouldBe "C:\\temp\\bar.txt"
      }
    }

    // === 4. Hidden Files (2 tests - documents current behavior) ===
    describe("isHidden property (Unix-style dot-prefix behavior)") {
      it("WHEN file starts with dot THEN isHidden is true") {
        // NOTE: This documents current implementation behavior (dot-prefix)
        // Windows native hidden files use file attributes, but we keep Unix compatibility
        filePath("C:\\temp\\.bashrc").isHidden shouldBe true
      }

      it("WHEN regular file name THEN isHidden is false") {
        filePath("C:\\temp\\document.txt").isHidden shouldBe false
      }
    }

    // === 5. Edge Cases (2 tests) ===
    describe("edge cases") {
      it("WHEN path has spaces THEN handled correctly") {
        val result = filePath("C:\\Program Files\\app.exe")
        result.name shouldBe "app.exe"
        result.parent()!!.absoluteNormalizedPathStr shouldBe "C:\\Program Files"
      }

      it("WHEN resolving with forward slashes THEN normalizes correctly") {
        val rootPath = filePath("C:\\temp")
        val result = rootPath.resolveStrictlyPrefixed(filePath("foo/bar.txt"))
        result.absoluteNormalizedPathStr shouldBe "C:\\temp\\foo\\bar.txt"
      }
    }

    // === 6. Existence Tests (2 tests - integration) ===
    describe("exists() tests") {
      val tempDir = Files.createTempDirectory("filePathWindowsTest").toString()
      val existingFilePath = filePath(Files.createTempFile(Paths.get(tempDir), "test", ".txt").toString())

      afterSpec {
        try {
          Paths.get(tempDir).toFile().deleteRecursively()
        } catch (e: Exception) {
          System.err.println("Cleanup failed: ${e.message}")
        }
      }

      it("WHEN path points to existing file THEN returns true") {
        existingFilePath.exists() shouldBe true
      }

      it("WHEN path is drive root C:\\ THEN exists returns true") {
        filePath("C:\\").exists() shouldBe true
      }
    }
  }
})
```

**Total Windows tests: 15**

---

## Part 3: Implementation Fixes (Minimal, High-Value)

### Fix 1: AbstractFilePath.name Property

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/file/AbstractFilePath.kt`

**Current:**
```kotlin
override val name: String
  get() {
    if (this.absoluteNormalizedPathStr == "/") {
      return "/"
    }
    return this.absoluteNormalizedPathStr.substringAfterLast("/")
  }
```

**Fixed:**
```kotlin
override val name: String
  get() {
    val path = this.absoluteNormalizedPathStr
    // Handle Unix root
    if (path == "/") {
      return "/"
    }
    // Handle Windows root (e.g., "C:\")
    if (path.matches(Regex("^[A-Za-z]:\\\\?$"))) {
      return path
    }
    // Handle both Unix (/) and Windows (\) separators
    val lastSepIndex = maxOf(path.lastIndexOf('/'), path.lastIndexOf('\\'))
    return if (lastSepIndex >= 0) path.substring(lastSepIndex + 1) else path
  }
```

### Fix 2: FilePath.relativeTo() - removeLeadingSlash

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FilePath.kt`

**Current:**
```kotlin
private fun removeLeadingSlash(uncleanResult: String): String {
  if (uncleanResult.startsWith("/")) {
    return uncleanResult.substring(1)
  }
  return uncleanResult
}
```

**Fixed:**
```kotlin
private fun removeLeadingSlash(uncleanResult: String): String {
  if (uncleanResult.startsWith("/") || uncleanResult.startsWith("\\")) {
    return uncleanResult.substring(1)
  }
  return uncleanResult
}
```

---

## Implementation Order

1. Add 6 new test cases to FilePathImplUnixyIntegTest.kt
2. Run Unix tests to verify they pass
3. Apply implementation fixes (name property, removeLeadingSlash)
4. Run Unix tests again to ensure fixes don't break anything
5. Create FilePathImplWindowsIntegTest.kt with 15 core tests
6. Commit changes

## File Changes Summary

| File | Change Type | Lines Changed |
|------|-------------|---------------|
| FilePathImplUnixyIntegTest.kt | Add tests | +30 lines |
| FilePathImplWindowsIntegTest.kt | New file | ~100 lines |
| AbstractFilePath.kt | Fix name property | ~10 lines |
| FilePath.kt | Fix removeLeadingSlash | ~3 lines |
