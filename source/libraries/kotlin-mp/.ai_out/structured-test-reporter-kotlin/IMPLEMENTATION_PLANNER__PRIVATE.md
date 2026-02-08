# Implementation Planner - Private State

## Session Context
- Feature: structured-test-reporter-kotlin
- Status: Plan Complete
- Date: 2026-01-13

## Key Decisions Made

### Architecture
- Using TestCaseExtension + PostAfterSpecExtension pattern (matches existing codebase)
- NOT using Kotest TestListener (too complex, global registration required)
- Separate extension that integrates with existing AsgardDescribeSpec

### Data Model
- Flat collection during test execution (TestResultEntry list)
- Tree building at write time (TestResultNode)
- Thread-safe via Mutex (kotlinx.coroutines.sync.Mutex per KMP guidelines)

### File Location
- `.out/test-results/${ModuleName}/${SpecClassName}.test.result.md`
- Module-aware to prevent collisions
- Deterministic names (no UUIDs/timestamps in filename)
- Already covered by existing .gitignore (`**/.out/`)

### Config
- Added via `enableStructuredTestReporter: Boolean = false` in AsgardDescribeSpecConfig
- Default FALSE to be non-invasive

## Files Analyzed

### Core Extension Infrastructure
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpec.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpecConfig.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/extensions/LoggingTestCaseExtension.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/extensions/PostAfterSpecExtension.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/extensions/StopOnFirstFailureExtension.kt`

### Reference Implementation (TypeScript)
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/test-utils/StructuredTestReporter.mts`

### Test Examples
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/AsgardDescribeSpecInActionIntegTest.kt`

## Kotest Version
- Version: 5.9.1 (from libs.versions.toml)
- Using TestCaseExtension with TestCase and TestResult
- TestCase has `name.testName`, `type`, `descriptor` properties

## Gitignore Verification
- Root `.gitignore` has `**/.out/` pattern
- No additional gitignore changes needed

## Open Items for Implementation
1. Determine exact API for extracting test hierarchy path from TestCase.descriptor
2. Decide on concrete module name extraction strategy (package parsing)
3. Consider if console output should be added later (deferred)

## Notes for Next Session
- Start with data structures (Step 1) - these are foundational
- TestResultCollector needs Mutex from kotlinx-coroutines (already in project)
- Keep markdown format simple - text-based status icons, no emojis
- Integration testing should use AsgardDescribeSpecInActionIntegTest as reference
