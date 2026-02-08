# Plan Review: Structured Test Reporter for Kotlin

## Executive Summary

The plan is **well-structured** and aligns with existing patterns in `AsgardDescribeSpec`. The approach of using `TestCaseExtension` for collection and `PostAfterSpecExtension` for writing is sound. However, there are **two critical issues** that need addressing: (1) the module name detection strategy is unreliable, and (2) the plan places files in `commonMain` but uses JVM-specific file I/O without platform abstraction. Minor simplifications are also possible.

## Critical Issues (BLOCKERS)

### 1. Module Name Detection is Unreliable and Overcomplicated
**Issue:** The proposed `Spec.getModuleName()` using `qualifiedName` parsing is fragile and not guaranteed to work.

```kotlin
// Proposed approach - fragile
fun Spec.getModuleName(): String {
    return this::class.qualifiedName
        ?.substringBefore(".src.")  // ".src." won't exist in package names
        ?.substringAfterLast(".")
        ?: "unknown"
}
```

**Impact:** Module name will likely always be "unknown" or incorrect. The `.src.` pattern doesn't appear in qualified class names - those contain package names like `com.asgard.testTools.SomeTest`, not file paths.

**Recommendation:** Simplify by removing module-level organization entirely. Use flat structure:
```
.out/test-results/{SpecClassName}.test.result.md
```
OR accept module name as a config parameter:
```kotlin
AsgardDescribeSpecConfig(
    enableStructuredTestReporter = true,
    structuredReporterModuleName = "thorgCore"  // Optional, defaults to flat
)
```

### 2. CommonMain File Placement with JVM-Only File I/O
**Issue:** Plan places `StructuredTestReportWriter.kt` in `commonMain` but file writing requires platform-specific implementation. Kotlin Multiplatform doesn't have built-in cross-platform file I/O.

**Impact:** Code won't compile for JS targets, or will require expect/actual declarations.

**Recommendation:** Since this feature is only useful for JVM tests (not JS tests in browser), place the implementation in `jvmMain`:
```
asgardTestTools/src/jvmMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/
```
The extension registration in `AsgardDescribeSpec` can remain in `commonMain` with a platform check or expect/actual for the writer.

**Alternative:** Use existing `com.asgard.core.file.File` abstraction if it supports the needed operations (verify this exists in commonMain with proper implementations).

## Major Concerns

### 1. Unnecessary Complexity in TestResultNode
**Concern:** The `TestResultNode` sealed class with `Container` and `Leaf` adds complexity for tree building when a simpler approach exists.

**Why:** The flat `List<TestResultEntry>` with `fullPath` already contains all hierarchical information. Tree building can be done during markdown generation without a separate data structure.

**Suggestion:** Remove `TestResultNode`. Generate markdown directly from sorted `List<TestResultEntry>` by tracking depth changes:
```kotlin
// Simpler approach - no intermediate tree structure
fun generateMarkdown(results: List<TestResultEntry>): String {
    val sortedByPath = results.sortedBy { it.fullPath.joinToString("/") }
    // Generate markdown by tracking path prefix changes
}
```

### 2. MutableList in TestResultNode.Container Violates Immutability Principle
**Concern:** `MutableList<TestResultNode>` in a data class.

**Why:** Per CLAUDE.md: "Favor Immutability - Use immutable data structures by default."

**Suggestion:** If `TestResultNode` is kept, use `List` and create new instances during tree construction:
```kotlin
data class Container(
    val name: String,
    val children: List<TestResultNode> = emptyList(),
) : TestResultNode()
```

### 3. Duration Tracking May Be Inaccurate
**Concern:** `durationMs: Long` in `TestResultEntry` assumes duration is available from `TestResult`.

**Why:** Need to verify Kotest's `TestResult` provides accurate duration for individual test cases.

**Suggestion:** Verify API availability. If unavailable, track start time in extension and calculate duration manually.

## Simplification Opportunities (PARETO)

### 1. Remove ERROR Status Distinction
**Current:** `PASSED, FAILED, ERROR, SKIPPED` - four states

**Simpler:** `PASSED, FAILED, SKIPPED` - three states. Kotest treats errors as failures for practical purposes.

**Value:** Reduces conditional logic. The distinction between `FAILED` (assertion) and `ERROR` (exception) is rarely useful in test reports.

### 2. Simplify Timestamp Format
**Current:** "ISO 8601 for consistency with logs, add human-readable as well"

**Simpler:** Just use ISO 8601. Adding two formats adds complexity for minimal value.

**Value:** Single format, less code, easier to parse programmatically.

### 3. Consider Skipping Collector Abstraction
**Current:** `TestResultCollector` as separate class with mutex.

**Simpler:** Embed collection directly in extension with simpler synchronization (tests typically run sequentially within a spec).

**Value:** One fewer class. However, keeping it separate aids testability - this is a reasonable trade-off.

## Minor Suggestions

1. **Test File Naming:** Consider using same pattern as TypeScript for consistency: `{TestName}.test.result.md` instead of nested `{ModuleName}/{SpecClassName}.test.result.md`.

2. **Configuration Default:** The plan recommends `enableStructuredTestReporter = false`. Consider making it configurable via environment variable for CI builds: `ASGARD_ENABLE_STRUCTURED_TEST_REPORTER=true`.

3. **KDoc Examples:** Add usage examples in KDoc for `AsgardDescribeSpecConfig.enableStructuredTestReporter` showing how to enable.

4. **Path Separator in Full Path:** Clarify whether `fullPath: List<String>` uses BDD terminology (GIVEN/WHEN/THEN) or describe/it terminology from Kotest.

## Strengths

1. **Follows Existing Patterns:** The use of `TestCaseExtension` mirrors `LoggingTestCaseExtension` exactly, making it easy to understand and maintain.

2. **Opt-In Design:** Defaulting to `false` prevents unexpected file creation and follows principle of least surprise.

3. **Thread-Safety Consideration:** Using `Mutex` for `TestResultCollector` shows awareness of potential concurrent test execution.

4. **Output Location:** Using `.out/` is smart - already gitignored, no additional configuration needed.

5. **Text-Based Status Icons:** Following CLAUDE.md guideline of no emojis is correct.

6. **Clean Integration Point:** Adding to `AsgardDescribeSpecConfig` is the right place for configuration.

7. **Comprehensive Test Strategy:** Unit + integration tests with clear scope.

## Verification Questions

1. Does `com.asgard.core.file.File` exist in `commonMain` with write capabilities? If yes, the JVM-only concern is mitigated.

2. What is the exact structure of `TestCase.name` and `TestCase.parent`? The plan references `TestCase.descriptor` but existing code uses `testCase.name.testName`. Clarify path extraction approach.

3. Will the reporter handle nested describe blocks correctly? Example:
   ```kotlin
   describe("A") {
       describe("B") {
           it("test") { }
       }
   }
   ```
   Verify `TestCase` provides full path `["A", "B", "test"]`.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Recommendation:** Address the two critical issues before implementation:
1. Simplify or parameterize module name detection
2. Clarify platform placement (jvmMain vs commonMain with abstraction)

The rest of the plan is solid. The suggested simplifications (removing `TestResultNode`, collapsing `ERROR` into `FAILED`) are nice-to-haves but not blocking.
