# File Path Windows Tests - Planning Summary

## Objective
Prepare the FilePath abstraction for Windows target support by:
1. Adding missing test cases to the existing Unix test file
2. Creating a Windows-specific test file

## Key Findings

### Current Implementation Status
- Uses Java's `Paths.get()` which handles both Unix and Windows path parsing
- Common logic in `AbstractFilePath` has Unix-specific assumptions:
  - `isHidden` uses dot-prefix check (Unix-only behavior)
  - `name` property uses "/" as separator
  - Root path checks use "/" literal

### Windows Compatibility Issues Identified
1. **isHidden property** - Currently checks for dot-prefix; Windows uses file attributes
2. **name property** - Uses `substringAfterLast("/")` which will fail on Windows
3. **Root path handling** - Checks for "/" literal; Windows uses "C:\" format
4. **removeLeadingSlash** - Checks for "/" prefix only

### Recommended Approach
1. Focus on test coverage first (this task)
2. Implementation fixes can follow based on test results
3. Use `SimplifiedOS.Windowsy` for Windows test filtering

## Deliverables Created
- plan_01_analysis.md - Test coverage analysis
- plan_02_implementation.md - Implementation plan
- plan_03_testing.md - Testing strategy

## Critical Files
- `asgardCore/src/jvmTest/kotlin/com/asgard/core/file/impl/FilePathImplUnixyIntegTest.kt`
- `asgardCore/src/commonMain/kotlin/com/asgard/core/file/AbstractFilePath.kt`
- `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FilePath.kt`
- `asgardCore/src/jvmMain/kotlin/com/asgard/core/file/impl/FilePathImplJVM.kt`
