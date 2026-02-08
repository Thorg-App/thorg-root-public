# Implementation Plan - FilePath Windows Tests

## Part 1: Missing Test Cases for Unix Test File

### File: FilePathImplUnixyIntegTest.kt

Add the following test cases to the existing file:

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
it("WHEN path has double dots before extension THEN strips only outermost extension") {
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

**Total new Unix tests: 7**

---

## Part 2: Windows Test File Structure

### File: FilePathImplWindowsIntegTest.kt

Location: `asgardCore/src/jvmTest/kotlin/com/asgard/core/file/impl/FilePathImplWindowsIntegTest.kt`

#### Key Test Categories

1. **Windows Root Path Tests** - C:\, D:\ handling, parent/name for roots
2. **resolveStrictlyPrefixed() Tests** - Windows path resolution
3. **relativeTo() Tests** - Parent path stripping with backslashes
4. **parent() Tests** - Parent directory with Windows paths
5. **name() Tests** - File name extraction with backslash separator
6. **isHidden Tests** - Document current behavior (dot-prefix based)
7. **exists() Tests** - Integration tests with temp files
8. **contains() Tests** - String search including backslash
9. **Path Normalization Tests** - Forward slash to backslash conversion
10. **UNC Path Tests** - Network paths (\\server\share)
11. **Equality Tests** - Path equality on Windows

---

## Part 3: Implementation Fixes Needed

Based on test failures that may occur, the following fixes are anticipated:

### 1. AbstractFilePath.name Property

**Current:** Uses `substringAfterLast("/")`

**Issue:** Windows paths use `\` as separator

**Fix Required:** Handle both separators or use platform-specific approach

### 2. AbstractFilePath.isHidden Property

**Current:** Uses `this.name.startsWith(".")`

**Issue:** Windows hidden files use file attributes, not dot-prefix

**Note:** Current implementation has TODO comment for Windows support. For now, keep dot-prefix behavior and document in tests.

### 3. FilePath.relativeTo() - removeLeadingSlash

**Current:** Checks for "/" prefix only

**Issue:** Windows paths may have "\" prefix after substring

**Fix Required:** Handle both slash types

### 4. Root Path Detection

**Current:** Checks for `"/"` literal

**Issue:** Windows roots are `C:\`, `D:\`, etc.

**Fix Required:** Add Windows root pattern matching

---

## Implementation Order

1. **First:** Add missing Unix test cases (7 tests)
2. **Second:** Create Windows test file
3. **Third:** Run tests on Unix to verify Unix tests pass
4. **Fourth:** Document Windows test expectations (some may fail until impl fixed)

## File Changes Summary

| File | Change Type | Estimated Lines |
|------|-------------|-----------------|
| FilePathImplUnixyIntegTest.kt | Add tests | +35 lines |
| FilePathImplWindowsIntegTest.kt | New file | ~350 lines |
