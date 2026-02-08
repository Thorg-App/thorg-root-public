# Implementation Plan: isRoot Property and addExtension Validation

## Overview

Add `isRoot` property to `FilePath` interface and modify `addExtension` to throw when called on root paths.

## Breaking Changes

- `addExtension()` now throws `AsgardVerifyException` when called on root paths
- **Previous behavior:** Returned invalid paths like `"/.txt"` or `"C:\.txt"`
- **New behavior:** Throws with message "Cannot add extension to root path"
- **Rationale:** Adding extensions to root paths is semantically invalid and likely indicates a bug in calling code

## Changes Summary

| File | Change |
|------|--------|
| `FilePath.kt` | Add `val isRoot: Boolean` property to interface |
| `AbstractFilePath.kt` | Convert private `isRoot()` method to public lazy property, add validation in `addExtension()` |
| `FilePathImplWindowsIntegTest.kt` | Update root addExtension test, add `isRoot` tests |
| `FilePathImplUnixyIntegTest.kt` | Update root addExtension test, add `isRoot` tests |

## Step 1: Modify FilePath Interface

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FilePath.kt`

Add after `isHidden`:
```kotlin
/**
 * Returns true if this path represents a filesystem root.
 * - On Unix/Linux/macOS: "/" is root
 * - On Windows: Drive roots like "C:\" are roots
 */
val isRoot: Boolean
```

## Step 2: Implement isRoot in AbstractFilePath

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/file/AbstractFilePath.kt`

1. Convert private `isRoot()` method to public lazy property:
```kotlin
override val isRoot: Boolean by lazy {
  when (SimplifiedOS.CURRENT) {
    SimplifiedOS.Unixy -> this.absoluteNormalizedPathStr == "/"
    SimplifiedOS.Windows -> this.absoluteNormalizedPathStr.matches(WINDOWS_ROOT_REGEX)
  }
}
```

2. Update `name` property: Change `if (isRoot())` to `if (isRoot)`

3. Update `stripOutermostExtension()`: Change `if (isRoot())` to `if (isRoot)`

4. Add validation to `addExtension()`:
```kotlin
verify(!isRoot) {
  MessageWithValues(
    "Cannot add extension to root path",
    Val(this.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
  )
}
```

## Step 3: Update Tests

### Windows Test (`FilePathImplWindowsIntegTest.kt`)

**Modify line 414-415:**
```kotlin
it("WHEN path is root 'C:\\' AND extensionToAdd is txt THEN throws exception") {
  val exception = shouldThrow<AsgardVerifyException> {
    filePath("C:\\").addExtension("txt")
  }
  exception.message shouldContain "Cannot add extension to root path"
}
```

**Add isRoot tests:**
```kotlin
describe("isRoot property tests") {
  it("WHEN path is C:\\ THEN isRoot should be true") {
    filePath("C:\\").isRoot shouldBe true
  }
  it("WHEN path is D:\\ THEN isRoot should be true") {
    filePath("D:\\").isRoot shouldBe true
  }
  it("WHEN path is C:\\temp THEN isRoot should be false") {
    filePath("C:\\temp").isRoot shouldBe false
  }
  it("WHEN path is relative (foo) THEN isRoot should be false") {
    filePath("foo").isRoot shouldBe false
  }
}
```

### Unix Test (`FilePathImplUnixyIntegTest.kt`)

**Modify line 401-402:**
```kotlin
it("WHEN path is root '/' AND extensionToAdd is txt THEN throws exception") {
  val exception = shouldThrow<AsgardVerifyException> {
    filePath("/").addExtension("txt")
  }
  exception.message shouldContain "Cannot add extension to root path"
}
```

**Add isRoot tests:**
```kotlin
describe("isRoot property tests") {
  it("WHEN path is / THEN isRoot should be true") {
    filePath("/").isRoot shouldBe true
  }
  it("WHEN path is /tmp THEN isRoot should be false") {
    filePath("/tmp").isRoot shouldBe false
  }
  it("WHEN path is relative (foo) THEN isRoot should be false") {
    filePath("foo").isRoot shouldBe false
  }
}
```

## Implementation Order

1. Step 1: Add `isRoot` to `FilePath` interface
2. Step 2: Implement in `AbstractFilePath`
3. Step 3: Update tests

## Build Commands

```bash
./gradlew "asgardCore:compileKotlinJvm" "asgardCore:compileTestKotlinJvm"
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.file.impl.FilePathImplUnixyIntegTest"
```
