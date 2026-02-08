# TestOutManagerImpl Test Coverage Summary

## Overview
Added comprehensive test coverage for `TestOutManagerImpl` with 42 passing tests covering all public methods and edge cases.

## Test File Location
`/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/out/impl/for_tests/testout/impl/TestOutManagerImplTest.kt`

## Test Methodology
- Uses plain `DescribeSpec` (not `AsgardDescribeSpec`) as required due to circular dependency
- Follows GIVEN/WHEN/THEN naming convention
- Clears accumulated lines at the start of each test to handle static backend
- Cleans up in `afterSpec` to ensure no test pollution

## Methods Tested

### 1. Factory Method
- **`standard()`**: Verified returns TestOutManagerImpl instance

### 2. OutFactory Property
- **`outFactory`**: Verified provides valid OutFactory that can create Out instances

### 3. Accumulated Lines Management
- **`clearAccumulatedLines()`**
  - Clears accumulated lines successfully
  - Multiple clears keep state empty

- **`accumulatedLines()`**
  - Empty when no logging
  - Captures single log line with correct level and message
  - Captures multiple log levels in order

### 4. Line Verification
- **`verifyNoLinesAtOrAbove(logLevel)`**
  - Passes when no lines present
  - Passes when lines below threshold
  - Throws when lines at threshold level
  - Throws when lines above threshold level

- **`anyLinesAtOrAbove(logLevel)`**
  - Returns false when no lines
  - Returns true when lines at exact level
  - Returns true when lines above threshold
  - Returns false when lines below threshold
  - Handles mixed log levels correctly

- **`linesAtOrAbove(logLevel)`**
  - Returns empty list when no lines
  - Returns lines at exact level
  - Filters correctly to return only lines at or above threshold
  - Tests edge cases with FATAL and DATA_ERROR levels

### 5. File Dumping
- **`dumpAccumulatedLinesToTmpFile()`**
  - Creates file with content when lines present
  - Creates file even when no lines
  - Each call creates a new unique file

- **`dumpAccumulatedLinesToFile(fileToDumpTo)`**
  - Writes to specific target file
  - Returns correct file reference
  - Content includes logged messages
  - Creates file even when no lines present

### 6. Log Level Override
- **`overrideLogLevelProvider(logLevelProvider)`**
  - Successfully suppresses logs below override level
  - Allows logs at or above override level

- **`resetLogLevelProvider()`**
  - Restores default log level behavior after override

**Implementation Note**: Tests create fresh `Out` instances after changing log level provider to ensure the new provider is picked up

### 7. Error Message Generation
- **`createMessageForOffendingLinesBreachDumpsLogs(breachThresholdLevel)`**
  - Creates message with details and dump file path
  - Includes all offending log levels in message
  - Lists all offending lines in output
  - Throws IllegalStateException when no offending lines present
  - Error message includes threshold level in exception

## Test Statistics
- **Total Tests**: 42
- **Passed**: 42
- **Failed**: 0

## Key Testing Patterns

### Edge Cases Covered
1. Empty accumulated lines
2. Lines exactly at threshold level
3. Mixed log levels (INFO, WARN, ERROR, FATAL, DATA_ERROR)
4. Multiple calls to same method
5. Override and reset sequences
6. File operations with and without content

### Log Levels Tested
- TRACE
- DEBUG
- INFO
- INFO_CHATTER
- INFO_VERBOSE
- INFO_HIGHLIGHT
- DATA_ERROR
- WARN
- ERROR
- FATAL

## Special Considerations

### Static Backend
Since `TestOutManagerImpl` delegates to `TestOutManagerStatic`, tests clear accumulated lines between test cases rather than creating new instances. This ensures test isolation despite the shared static state.

### Log Level Provider Override
When testing log level override functionality, new `Out` instances must be created AFTER changing the log level provider to ensure they pick up the new provider. Existing `Out` instances created before the override do not automatically update.

### Circular Dependency
Cannot use `AsgardDescribeSpec` because `TestOutManagerImpl` is a dependency of `AsgardDescribeSpec`. Tests use plain Kotest `DescribeSpec` instead.

## Running Tests
```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.out.impl.for_tests.testout.impl.TestOutManagerImplTest"
```
