# Testing Strategy - FilePath Windows Tests

## Test Execution

### Running Unix Tests

```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.file.impl.FilePathImplUnixyIntegTest"
```

Only runs on Mac/Linux (SimplifiedOS.Unixy).

### Running Windows Tests

```bash
set ASGARD_RUN_INTEG_TESTS=true
.\gradlew singleJvmTestAuto -PtestClass="com.asgard.core.file.impl.FilePathImplWindowsIntegTest"
```

Only runs on Windows (SimplifiedOS.Windowsy).

## Test Data Strategy

### Static Test Paths

**Unix:**
- `/tmp/foo.txt`
- `/home/user/.bashrc`
- `/`

**Windows:**
- `C:\temp\foo.txt`
- `C:\Users\user\document.txt`
- `C:\`
- `\\server\share\folder` (UNC paths)

### Dynamic Test Paths (Integration Tests)

Use temp directories:

```kotlin
val tempDir = Files.createTempDirectory("testPrefix").toString()
// ... run tests ...
// Clean up in afterSpec
```

## Edge Cases to Test

### Cross-Platform Path Input
- Forward slashes should work as input on Windows

### Root Path Handling
- Unix: `/` has no parent
- Windows: `C:\` has no parent, each drive is separate root

### Hidden Files
- Unix: Files starting with `.` are hidden
- Windows: Hidden determined by file attribute (current impl uses dot-prefix)

## Test Isolation

Each test should:
1. Create any required temp files
2. Use unique paths to avoid conflicts
3. Clean up in `afterSpec`
4. Not depend on order of execution

## Verification Checklist

Before submitting:
- [ ] All Unix tests pass on Mac/Linux
- [ ] All Windows tests pass on Windows
- [ ] No tests skipped unexpectedly
- [ ] Edge cases covered
- [ ] Cleanup code present in afterSpec
- [ ] Test names are descriptive
