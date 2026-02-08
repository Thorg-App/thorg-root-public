# PLANNER Private Context - Phase 01 Dual Output

## Key Findings from Code Exploration

### Module Configuration
- `asgardTestTools` is JVM-only (no JS target, no `jsMain` source set)
- `kotlinx.serialization.json` is in `commonMain` dependencies
- Serialization plugin applied globally via `buildlogic.kotlin-multiplatform.gradle.kts`
- Therefore `@Serializable` annotations will work in commonMain

### Gitignore Confirmation
- Root `.gitignore` line 43: `**/.out/`
- This means `test-results/.out/` will be automatically gitignored
- No additional `.gitignore` changes needed

### System.err.println in commonMain
- The existing `StructuredTestReportWriter.kt` uses `System.err.println` in `commonMain`
- This works because `asgardTestTools` only targets JVM (no JS target)
- No need to create expect/actual for error logging

### File Abstraction
- Uses custom `File` interface from `com.asgard.core.file`
- `file(path: String)` and `directory(path: String)` are factory functions
- `File.writeText(text: String): File` creates/overwrites
- `Directory.mkdirs()` for directory creation
- `Directory.exists()` for existence check

### Call Site (AsgardDescribeSpec line 144)
```kotlin
val outputFile = StructuredTestReportWriter.write(specTestResults, outFactory)
if (outputFile != null) {
  out.info("structured_test_report_written", outputFile.toVal())
}
```
- Only uses returned File for logging
- No behavioral change needed at call site

### Data Model Summary
- `SpecTestResults`: specClassName (String), results (List<TestResultEntry>), timestamp (Instant)
  - Computed: overallStatus, failedTests, totalDuration, passedCount, failedCount, skippedCount
- `TestResultEntry`: testName, fullPath (List<String>), status (TestResultStatus), duration (Duration), errorMessage (String?)
  - Computed: containerPath, durationMs (Long), fullPathAsString()
- `TestResultStatus`: enum PASSED, FAILED, SKIPPED

### Test File Structure
- Uses `AsgardDescribeSpec` (Kotest DescribeSpec with GIVEN/WHEN/THEN)
- 5 test groups covering: all pass, mixed, nested, empty, all skipped
- Tests only cover `generateMarkdown()` -- no `write()` tests
- Tests use `Clock.System.now()` for timestamp (volatile but not asserted)

### Existing Test Assertions That Need Updating
1. `markdown shouldContain "**Status:** PASSED"` -- change to frontmatter format
2. `markdown shouldContain "2 passed, 0 failed, 0 skipped"` -- change to individual frontmatter fields
3. `markdown shouldContain "# Test Results: MyPassingSpec"` -- remove (replaced by frontmatter spec field)
4. `markdown shouldContain "**Status:** FAILED"` -- change to frontmatter format
5. `markdown shouldContain "**Status:** SKIPPED"` -- change to frontmatter format

### Existing Test Assertions That Stay As-Is
- `shouldNotContain "## Failed Tests"` (still valid)
- `shouldContain "[PASS] should pass test 1"` (still valid, just without duration suffix now)
- `shouldContain "## Failed Tests"` (still valid)
- `shouldContain "describe block > context block > failing test"` (still valid)
- `shouldContain "Error: Expected 1 but got 2"` (still valid)
- `shouldContain "[FAIL] failing test"` (still valid)
- `shouldContain "- level1"` etc. (still valid)
- `shouldContain "[SKIP]"` (still valid)
- `shouldContain "*No tests were run*"` (still valid)

### Risk Assessment
- LOW RISK: Changes are well-scoped to one writer class + tests
- The only concern is the frontmatter YAML construction -- since values are simple (no special chars except potentially $ in class names), manual construction is safe
- specClassName quoting: recommend always quoting to handle edge cases like `Outer$Inner`
