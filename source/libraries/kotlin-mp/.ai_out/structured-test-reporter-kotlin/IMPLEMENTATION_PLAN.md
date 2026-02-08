# Structured Test Reporter for Kotlin - Implementation Plan

## Summary

Add a structured test reporter to Kotlin's `AsgardDescribeSpec` that writes markdown files containing test results with BDD-style nested structure. The reporter will capture test hierarchy (describe/context/it blocks), track pass/fail status, and output human-readable markdown files that are overwritten on each run. This mirrors the existing TypeScript `StructuredTestReporter.mts` functionality.

## Approach

**Selected Approach: SpecExtension with Accumulated TestCase Results**

Use a combination of:
1. `TestCaseExtension` to intercept individual test results and build the test tree
2. `SpecExtension` (via `PostAfterSpecExtension`) to write the markdown file after spec completion

**Why this approach:**
- Leverages existing extension infrastructure in `AsgardDescribeSpec`
- Minimal coupling - the reporter is a separate extension that can be enabled/disabled via config
- Uses Kotest's `TestCase.descriptor` for hierarchical path reconstruction
- Aligns with existing patterns (`LoggingTestCaseExtension`, `StopOnFirstFailureExtension`)

**Alternatives Considered:**
1. **Kotest TestListener** - More complex, requires global registration
2. **Direct override of test execution** - Too invasive, breaks separation of concerns
3. **Writing after each test** - Inefficient, creates file contention

## Architecture Overview

```
AsgardDescribeSpec
    |
    +-- StructuredTestReporterExtension (new - TestCaseExtension)
    |       |
    |       +-- Intercepts each test, records result in TestResultCollector
    |
    +-- PostAfterSpecExtension (existing)
            |
            +-- Triggers StructuredTestReportWriter after spec completes
```

## Data Structures

### TestResultEntry
Represents a single test case result.

```kotlin
// Location: asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/data/TestResultEntry.kt
data class TestResultEntry(
    val testName: String,
    val fullPath: List<String>,  // ["describe-1", "context-A", "it should do X"]
    val status: TestResultStatus,
    val errorMessage: String? = null,
    val durationMs: Long,
)

enum class TestResultStatus {
    PASSED,
    FAILED,
    ERROR,
    SKIPPED,
}
```

### SpecTestResults
Aggregates all test results for a spec.

```kotlin
// Location: asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/data/SpecTestResults.kt
data class SpecTestResults(
    val specName: String,
    val moduleName: String,
    val results: List<TestResultEntry>,
    val timestamp: Instant,
) {
    val overallStatus: TestResultStatus
        get() = when {
            results.any { it.status == TestResultStatus.FAILED || it.status == TestResultStatus.ERROR } -> TestResultStatus.FAILED
            results.all { it.status == TestResultStatus.SKIPPED } -> TestResultStatus.SKIPPED
            else -> TestResultStatus.PASSED
        }

    val failedTests: List<TestResultEntry>
        get() = results.filter { it.status in listOf(TestResultStatus.FAILED, TestResultStatus.ERROR) }
}
```

### TestResultNode (for tree building)
Used internally to build the hierarchical markdown output.

```kotlin
// Location: asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/data/TestResultNode.kt
sealed class TestResultNode {
    data class Container(
        val name: String,
        val children: MutableList<TestResultNode> = mutableListOf(),
    ) : TestResultNode()

    data class Leaf(
        val entry: TestResultEntry,
    ) : TestResultNode()
}
```

## Extension Integration

### StructuredTestReporterExtension

```kotlin
// Location: asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/extensions/StructuredTestReporterExtension.kt
class StructuredTestReporterExtension(
    private val collector: TestResultCollector,
) : TestCaseExtension {

    override suspend fun intercept(
        testCase: TestCase,
        execute: suspend (TestCase) -> TestResult,
    ): TestResult {
        val result = execute(testCase)

        // Only record leaf tests (not describe/context containers)
        if (testCase.type == TestType.Test) {
            collector.record(testCase, result)
        }

        return result
    }
}
```

### TestResultCollector

```kotlin
// Location: asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/TestResultCollector.kt
class TestResultCollector {
    private val results = mutableListOf<TestResultEntry>()
    private val mutex = Mutex()

    suspend fun record(testCase: TestCase, result: TestResult) {
        mutex.withLock {
            results.add(testCase.toTestResultEntry(result))
        }
    }

    suspend fun getResults(): List<TestResultEntry> = mutex.withLock { results.toList() }

    suspend fun clear() = mutex.withLock { results.clear() }
}
```

### Integration into AsgardDescribeSpec

Modify `AsgardDescribeSpec` to conditionally add the reporter:

```kotlin
// In AsgardDescribeSpec.addExtensions()
if (config.enableStructuredTestReporter) {
    val collector = TestResultCollector()
    extension(StructuredTestReporterExtension(collector))

    // Register post-spec action to write report
    // (integrate with existing PostAfterSpecExtension pattern)
}
```

## File Organization and Naming

### Output Location
```
${KOTLIN_MP_ROOT}/.out/test-results/${ModuleName}/${SpecClassName}.test.result.md
```

Example:
```
.out/test-results/asgardCore/NoteNameUtilTest.test.result.md
.out/test-results/thorgCore/VaultIntegTest.test.result.md
```

**Rationale:**
- `.out/` is already gitignored (`**/.out/` in root .gitignore)
- Module-aware to prevent filename collisions
- Deterministic filenames (no timestamps/UUIDs) for easy diffing and overwriting

### Module Name Detection
Derive module name from the spec's package or class location. Fallback to "unknown" if not determinable.

```kotlin
// Utility to extract module name
fun Spec.getModuleName(): String {
    // Parse from class location or use fallback
    return this::class.qualifiedName
        ?.substringBefore(".src.")
        ?.substringAfterLast(".")
        ?: "unknown"
}
```

## Markdown Format Specification

### Template

```markdown
# Test Results: {SpecClassName}

**Status:** {PASSED|FAILED}
**Run at:** {ISO timestamp}
**Module:** {moduleName}
**Duration:** {total duration}ms

---

## Failed Tests

{If any failures, list them with full paths:}
- describe-1 > context-A > it should do X
  - Error: {error message}
- describe-2 > it should do Y
  - Error: {error message}

---

## Test Results

- describe-1
  - context-A
    - [PASS] it should do X (12ms)
    - [FAIL] it should do Y (5ms)
  - [PASS] it should do Z (3ms)
- describe-2
  - [SKIP] it should do W
```

### Status Icons (Text-based for compatibility)
- `[PASS]` - Test passed
- `[FAIL]` - Test failed or errored
- `[SKIP]` - Test skipped/ignored

**Note:** Avoiding emojis as per CLAUDE.md guidelines.

## Implementation Steps

### Step 1: Create Data Structures
1. Create directory: `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/data/`
2. Create `TestResultStatus.kt` enum
3. Create `TestResultEntry.kt` data class
4. Create `SpecTestResults.kt` data class
5. Create `TestResultNode.kt` sealed class

### Step 2: Create TestResultCollector
1. Create `TestResultCollector.kt` in `structured_reporter/`
2. Implement thread-safe collection using Mutex
3. Add conversion extension `TestCase.toTestResultEntry(TestResult)`

### Step 3: Create StructuredTestReporterExtension
1. Create `StructuredTestReporterExtension.kt` in `extensions/`
2. Implement `TestCaseExtension` interface
3. Filter to only record leaf tests (TestType.Test)

### Step 4: Create MarkdownReportWriter
1. Create `StructuredTestReportWriter.kt` in `structured_reporter/`
2. Implement tree building from flat results
3. Implement markdown generation
4. Implement file writing with directory creation

### Step 5: Integrate into AsgardDescribeSpec
1. Add `enableStructuredTestReporter: Boolean = false` to `AsgardDescribeSpecConfig`
2. Wire up extension in `AsgardDescribeSpec.addExtensions()`
3. Integrate report writing with `PostAfterSpecExtension`

### Step 6: Update .gitignore (if needed)
1. Verify `.out/` pattern already covers the output location
2. If not, add specific pattern for test results

### Step 7: Add Tests
1. Create `StructuredTestReporterExtensionTest.kt`
2. Create `StructuredTestReportWriterTest.kt`
3. Create `TestResultCollectorTest.kt`
4. Create integration test demonstrating full flow

### Step 8: Documentation
1. Add KDoc to all public classes
2. Update `AsgardDescribeSpecConfig` documentation
3. Consider adding usage example in existing test files

## Dependencies and Sequencing

```
Step 1 (Data Structures)
    |
    v
Step 2 (TestResultCollector) ----+
    |                            |
    v                            |
Step 3 (Extension) <-------------+
    |
    v
Step 4 (MarkdownWriter)
    |
    v
Step 5 (Integration)
    |
    +--> Step 6 (gitignore) [parallel]
    |
    v
Step 7 (Tests)
    |
    v
Step 8 (Documentation)
```

**Parallelizable:**
- Steps 2 and 3 can be developed in parallel
- Step 6 can be done anytime

## Testing Strategy

### Unit Tests
1. **TestResultCollector**: Thread-safety, accumulation, clearing
2. **Tree Building**: Verify flat list converts to correct hierarchy
3. **Markdown Generation**: Verify output format for various scenarios (all pass, some fail, all fail, mixed)
4. **Path Extraction**: Verify TestCase path extraction works correctly

### Integration Tests
1. **End-to-End Flow**: Run a spec with known tests, verify markdown file content
2. **File Overwrite**: Run twice, verify file is overwritten (not appended)
3. **Nested Hierarchy**: Verify deeply nested describe/context blocks render correctly

### Test Location
```
asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/structured_reporter/
    TestResultCollectorTest.kt
    StructuredTestReportWriterTest.kt
    StructuredTestReporterIntegTest.kt
```

## Risks and Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Kotest TestCase.descriptor API changes | Low | Medium | Pin Kotest version, add defensive checks |
| Module name extraction unreliable | Medium | Low | Fallback to "unknown", document behavior |
| File write failures (permissions, disk space) | Low | Low | Catch exceptions, log warning, don't fail tests |
| Thread-safety issues in collector | Medium | Medium | Use Mutex, add concurrent tests |
| Large test suites create huge markdown | Low | Low | No mitigation needed - markdown scales well |

## Open Questions

1. **Default enabled?** - Should `enableStructuredTestReporter` default to `true` or `false`?
   - **Recommendation**: Default to `false` to avoid unexpected file creation. Users opt-in.

2. **Module name extraction** - Best approach for determining module name from Spec?
   - **Recommendation**: Start with package-based heuristic, refine if needed.

3. **Timestamp format** - Use ISO 8601 or human-readable local time?
   - **Recommendation**: ISO 8601 for consistency with logs, add human-readable as well.

4. **Console output** - Should we also print structured output to console (like TS version)?
   - **Recommendation**: No - start with file-only. Console output adds complexity and may conflict with existing console logging.

## Success Criteria

1. Running a test spec with `enableStructuredTestReporter = true` produces a markdown file
2. Markdown file contains correct hierarchical test structure
3. Failed tests are prominently listed at the top
4. File is overwritten on each run (no accumulation)
5. No impact on test execution time (< 10ms overhead per spec)
6. Thread-safe for parallel test execution
7. All new code has unit tests with > 80% coverage
