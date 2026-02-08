# Implementation Plan: Phase 01 - Dual Output (Frontmatter Markdown + JSON Metadata)

## 1. Problem Understanding

**Goal**: Modify `StructuredTestReportWriter` to produce two files per spec instead of one:
1. A **committable markdown** file with YAML frontmatter (stable metadata) and a clean body (no volatile timestamps/durations)
2. A **gitignored JSON** file with full machine-readable results including all volatile data

**Key Constraint**: The markdown file must produce identical output when tests have identical behavior (same tests, same results), enabling meaningful git diffs that show only actual behavioral changes.

**Assumptions**:
- `asgardTestTools` is JVM-only (no JS target) -- confirmed from build config
- `kotlinx.serialization.json` is available in `commonMain` -- confirmed from `asgardTestTools.build.gradle.kts`
- The serialization plugin is applied project-wide via `buildlogic.kotlin-multiplatform.gradle.kts`
- `**/.out/` is in root `.gitignore` -- confirmed, so `test-results/.out/` will be automatically gitignored
- `kotlin.time.Instant.toString()` produces ISO 8601 -- sufficient for JSON timestamps
- The `write()` method caller in `AsgardDescribeSpec` (line 144) only uses the returned `File?` for logging -- no behavioral change needed at that call site

## 2. High-Level Architecture

```
SpecTestResults (data)
       |
       v
StructuredTestReportWriter
       |
       +-- generateMarkdown(results) --> String
       |       |-- buildFrontmatter()     (NEW helper)
       |       |-- buildMarkdownBody()    (refactored from current body logic)
       |
       +-- generateJson(results) --> String  (NEW)
       |
       +-- write(results, outFactory?) --> File?
               |-- writes markdown to:  test-results/{SpecClassName}.test.result.md
               |-- writes JSON to:      test-results/.out/{SpecClassName}.test.result.json
```

**No changes to**: `SpecTestResults`, `TestResultEntry`, `TestResultStatus`, `TestResultCollector`, `AsgardDescribeSpec`

## 3. Implementation Phases

### Phase A: Refactor `generateMarkdown()` to Frontmatter + Clean Body

**Goal**: Transform markdown output from current format (header lines with volatile data) to YAML frontmatter + clean hierarchical body.

**Components Affected**: `StructuredTestReportWriter.generateMarkdown()`, `appendHierarchicalTests()`

**Key Steps**:

1. **Replace the header block** (lines 63-70 in current source) with a YAML frontmatter block:
   ```
   ---
   spec: {specClassName}
   status: {PASSED|FAILED|SKIPPED}
   total: {totalCount}
   passed: {passedCount}
   failed: {failedCount}
   skipped: {skippedCount}
   ---
   ```
   - `total` is a new computed property needed on `SpecTestResults`. Use `results.results.size` directly instead of adding a property (KISS).
   - Frontmatter values are deterministic (no timestamps, no durations) -- this is what makes the file diff-stable.

2. **Remove the `# Test Results:` header line** -- the frontmatter `spec:` field replaces it. The markdown body starts directly with content sections.

3. **Keep the Failed Tests section** exactly as-is (lines 73-85). It is behavior-dependent, not volatile. However, remove the `---` separator after it (line 84) since frontmatter already provides visual separation at the top.

4. **Remove the `## All Tests` header** -- the hierarchical list follows naturally after any Failed Tests section (or directly after frontmatter if no failures).

5. **Modify `appendHierarchicalTests()`**: Remove `(${entry.durationMs}ms)` from line 129. The test entry line becomes:
   ```
   $testIndent- $statusIcon ${entry.testName}
   ```

6. **Keep** the `*No tests were run*` empty-results case as-is.

**Verification**: Compile with `./gradlew asgardTestTools:compileKotlinJvm`

### Phase B: Add `generateJson()` Method

**Goal**: Produce a full machine-readable JSON representation of test results using `kotlinx.serialization`.

**Components Affected**: `StructuredTestReportWriter` (new method), new data classes for JSON serialization

**Key Steps**:

1. **Design Decision: `@Serializable` data classes vs StringBuilder JSON**

   **Recommendation: Use `@Serializable` data classes.** `kotlinx.serialization` is available and the plugin is applied. This is the idiomatic, maintainable approach. Manual StringBuilder JSON is error-prone and violates KISS when a proper serialization library exists.

2. **Create `@Serializable` mirror data classes** in a new file `StructuredTestReportJsonModel.kt` in the same `structured_reporter` package. These are thin serialization-specific DTOs:

   ```
   @Serializable data class SpecTestResultsJson(
     val specClassName: String,
     val timestamp: String,        // ISO 8601 from Instant.toString()
     val totalDurationMs: Long,
     val overallStatus: String,    // "PASSED" / "FAILED" / "SKIPPED"
     val passed: Int,
     val failed: Int,
     val skipped: Int,
     val tests: List<TestResultEntryJson>,
   )

   @Serializable data class TestResultEntryJson(
     val testName: String,
     val fullPath: List<String>,
     val status: String,
     val durationMs: Long,
     val errorMessage: String? = null,
   )
   ```

   - Place in: `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/StructuredTestReportJsonModel.kt`
   - These are **internal** to the reporter -- no need for public API. Mark with `internal` visibility.

3. **Add a `toJson()` extension** on `SpecTestResults` in the same file to convert from domain model to serializable DTO:
   ```kotlin
   internal fun SpecTestResults.toJsonModel(): SpecTestResultsJson
   ```

4. **Add `generateJson(results: SpecTestResults): String`** method to `StructuredTestReportWriter`:
   - Converts to JSON model via `results.toJsonModel()`
   - Serializes with `Json { prettyPrint = true }.encodeToString(jsonModel)`
   - The `Json` instance should be a `companion object` / top-level val for reuse (not created per call)

**Verification**: Compile with `./gradlew asgardTestTools:compileKotlinJvm`

### Phase C: Update `write()` Method for Dual Output

**Goal**: Write both markdown and JSON files to their respective directories.

**Components Affected**: `StructuredTestReportWriter.write()`, constants

**Key Steps**:

1. **Replace** the `OUTPUT_DIR` constant with:
   ```kotlin
   private const val MARKDOWN_OUTPUT_DIR = "test-results"
   private const val METADATA_OUTPUT_DIR = "test-results/.out"
   ```

2. **Update `write()`** to:
   - Create both directories if needed
   - Write markdown to `$MARKDOWN_OUTPUT_DIR/${results.specClassName}.test.result.md`
   - Write JSON to `$METADATA_OUTPUT_DIR/${results.specClassName}.test.result.json`
   - Return the markdown file (primary output, logged by `AsgardDescribeSpec`)
   - **Error handling**: Wrap each write independently so a JSON write failure does not prevent markdown from being written (and vice versa). Log each failure to stderr independently. Return null only if markdown write fails.

3. **Update KDoc** on `StructuredTestReportWriter` class and `write()` method to reflect dual output.

**Verification**: Compile with `./gradlew asgardTestTools:compileKotlinJvm asgardTestTools:compileTestKotlinJvm`

### Phase D: Update Tests

**Goal**: Update all existing tests and add new tests for the changed format and JSON output.

**Components Affected**: `StructuredTestReportWriterTest.kt`

**Key Steps**:

1. **Update existing `generateMarkdown` tests** -- each test needs assertion changes:

   **Test group: "GIVEN test results with all passing tests"**
   - `"THEN markdown should have PASSED overall status"`: Change `markdown shouldContain "**Status:** PASSED"` to assert YAML frontmatter contains `status: PASSED`. Also assert NO `# Test Results:` header.
   - `"THEN markdown should show test counts"`: Change to assert frontmatter contains `total: 2`, `passed: 2`, `failed: 0`, `skipped: 0` (individual frontmatter fields instead of the old inline string).
   - `"THEN markdown should NOT have Failed Tests section"`: Keep as-is (assertion still valid).
   - `"THEN markdown should show [PASS] for each test"`: Keep as-is (assertion still valid).
   - **Add**: `"THEN markdown should NOT contain timestamps or durations"`: Assert `shouldNotContain "ms)"`, `shouldNotContain "Run at:"`, `shouldNotContain "Duration:"`.

   **Test group: "GIVEN test results with some failing tests"**
   - `"THEN markdown should have FAILED overall status"`: Change to frontmatter assertion.
   - `"THEN markdown should have Failed Tests section with full path"`: Keep as-is.
   - `"THEN markdown should show [FAIL] for failing test"`: Keep as-is.

   **Test group: "GIVEN test results with nested hierarchy"**
   - `"THEN markdown should show hierarchical structure"`: Keep as-is.
   - `"THEN markdown should show [SKIP] for skipped tests"`: Keep as-is.
   - **Add**: `"THEN markdown should NOT contain duration suffixes"`: Assert no `(Xms)` patterns.

   **Test group: "GIVEN empty test results"**
   - `"THEN markdown should indicate no tests were run"`: Keep as-is.
   - `"THEN overall status should be PASSED (no failures)"`: Change to frontmatter assertion.

   **Test group: "GIVEN test results with only skipped tests"**
   - `"THEN overall status should be SKIPPED"`: Change to frontmatter assertion.

2. **Add new YAML frontmatter structure tests**:

   - `"THEN markdown should start with YAML frontmatter delimiters"`: Assert starts with `---\n` and contains a second `---\n`.
   - `"THEN frontmatter should contain spec class name"`: Assert `spec: MyPassingSpec`.

3. **Add `generateJson` test group**:

   ```
   describe("StructuredTestReportWriter.generateJson") {
     describe("GIVEN test results with mixed statuses") {
       // Use the same mixed-status fixture from the markdown tests

       it("THEN JSON should contain specClassName")
       it("THEN JSON should contain timestamp in ISO 8601")
       it("THEN JSON should contain totalDurationMs")
       it("THEN JSON should contain overall status")
       it("THEN JSON should contain counts (passed, failed, skipped)")
       it("THEN JSON should contain per-test entries with durations")
       it("THEN JSON should contain error messages for failed tests")
     }

     describe("GIVEN empty test results") {
       it("THEN JSON should have empty tests array")
       it("THEN JSON should have zero counts")
     }
   }
   ```

   For JSON assertions, parse the JSON string with `Json.decodeFromString<SpecTestResultsJson>(json)` and assert on the deserialized object. This validates both serialization and structure in a maintainable way.

4. **Add stability test**:

   ```
   describe("GIVEN identical inputs") {
     it("THEN generateMarkdown produces identical output") {
       // Create a SpecTestResults with a FIXED timestamp
       // Call generateMarkdown twice
       // Assert outputs are equal
     }
   }
   ```

   Important: Use a fixed `Instant` value (e.g., `Instant.fromEpochMilliseconds(1700000000000)`) for the stability test -- the existing tests use `Clock.System.now()` which is fine for them since they don't depend on timestamp stability, but the stability test explicitly verifies the invariant.

   Note: The markdown no longer contains timestamps, so the stability test with `Clock.System.now()` would also pass. But using a fixed instant is clearer about the intent and more robust.

**Verification**: Run tests with `./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.structured_reporter.StructuredTestReportWriterTest"`

### Phase E: Build Verification

**Goal**: Confirm full build passes.

**Key Steps**:
1. `./gradlew asgardTestTools:compileKotlinJvm asgardTestTools:compileTestKotlinJvm`
2. `./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.structured_reporter.StructuredTestReportWriterTest"`
3. Full module test: `./gradlew asgardTestTools:jvmTest`

## 4. Technical Considerations

### YAML Frontmatter Format

The frontmatter must be manually constructed (not via a YAML library). The values are all simple scalars (strings, ints) with no special characters that need escaping, so manual construction is safe and avoids adding a YAML dependency.

One edge case: if `specClassName` contains a colon (e.g., nested classes like `Outer$Inner`), YAML would need quoting. **Recommendation**: Always quote the `spec` value for safety:
```
spec: "com.example.MySpec"
```

### JSON Serialization Approach

Using `@Serializable` data classes with `kotlinx.serialization` is the right choice because:
- The library is already a dependency
- The serialization plugin is already applied
- It produces correct, well-formatted JSON without manual string escaping
- The DTOs serve as a schema definition

The JSON model classes are intentionally **separate** from the domain model (`SpecTestResults`/`TestResultEntry`). This is correct because:
- Domain model uses `Duration` and `Instant` (Kotlin time types) -- serializing these directly would require custom serializers
- The JSON model uses primitive types (`Long`, `String`) which are trivially serializable
- Decoupling means the JSON schema can evolve independently

### Error Handling in `write()`

The current pattern catches all exceptions and logs to stderr. The dual-write version should:
- Try markdown write first
- Try JSON write second (independently)
- Log each failure separately
- Return `null` only if the markdown write fails (JSON failure is degraded but not critical)

This matches the graceful degradation requirement.

### File Path Considerations

The current code uses relative paths (`".out/test-results"`), which resolves relative to the process working directory. The new paths (`"test-results"` and `"test-results/.out"`) follow the same convention. This is correct because Gradle runs tests with the module directory as the working directory.

## 5. Testing Strategy

### Key Scenarios

| Scenario | What to Verify |
|----------|---------------|
| All tests pass | Frontmatter has `status: PASSED`, no Failed Tests section |
| Some tests fail | Frontmatter has `status: FAILED`, Failed Tests section present with error messages |
| All tests skipped | Frontmatter has `status: SKIPPED` |
| Empty results | `*No tests were run*` in body, `status: PASSED` in frontmatter |
| Nested hierarchy | Correct indentation, container headings, no duration suffixes |
| JSON contains full data | Timestamp, durations, statuses, errors all present |
| Stability | Same input produces identical markdown output |
| No volatile data in markdown | No timestamps, no durations anywhere in markdown output |

### What NOT to Test (out of scope)

- File I/O in `write()` -- the existing test file does not test this (it tests `generateMarkdown()` only), and adding file system tests would require temp directory management. This is a deliberate scope decision aligned with the existing test approach.
- `AsgardDescribeSpec` integration -- out of scope per design doc.

## 6. Files to Create/Modify

| File | Action | Description |
|------|--------|-------------|
| `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/StructuredTestReportWriter.kt` | MODIFY | Refactor `generateMarkdown()`, add `generateJson()`, update `write()`, update constants |
| `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/StructuredTestReportJsonModel.kt` | CREATE | `@Serializable` JSON DTOs + mapping function |
| `asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/structured_reporter/StructuredTestReportWriterTest.kt` | MODIFY | Update existing tests, add JSON tests, add stability test |

## 7. Acceptance Criteria (for automated verification)

- [ ] `./gradlew asgardTestTools:compileKotlinJvm` succeeds
- [ ] `./gradlew asgardTestTools:compileTestKotlinJvm` succeeds
- [ ] `StructuredTestReportWriterTest` passes: `./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.structured_reporter.StructuredTestReportWriterTest"`
- [ ] Markdown output starts with `---` frontmatter and contains `spec:`, `status:`, `total:`, `passed:`, `failed:`, `skipped:` fields
- [ ] Markdown body contains `[PASS]`/`[FAIL]`/`[SKIP]` markers without `(Xms)` suffixes
- [ ] Markdown contains NO `**Run at:**`, `**Duration:**`, `**Status:**`, `**Tests:**` lines
- [ ] JSON output deserializes to `SpecTestResultsJson` with all fields populated
- [ ] JSON contains `timestamp`, `totalDurationMs`, per-test `durationMs` values
- [ ] `generateMarkdown()` produces identical output for identical inputs (stability)
- [ ] Failed Tests section still appears in markdown body when there are failures
- [ ] `MARKDOWN_OUTPUT_DIR` = `"test-results"`, `METADATA_OUTPUT_DIR` = `"test-results/.out"`
- [ ] Constants `OUTPUT_DIR` = `".out/test-results"` is removed

## 8. Open Questions / Decisions Needed

None -- all decisions were addressed in the approved high-level design and task specification.

## 9. Sequence of Implementation

The recommended implementation order is: **A -> B -> C -> D -> E** (sequential, each phase builds on the prior).

However, Phase B (JSON model + `generateJson()`) is independent of Phase A (markdown refactor) and could be done in parallel by a second implementor. Phase C depends on both A and B. Phase D depends on A and B being complete to know the expected output format.

**Suggested commit points**:
- After Phase A+B: "Refactor markdown to frontmatter format and add JSON generation"
- After Phase C: "Update write() for dual output paths"
- After Phase D: "Update tests for new markdown and JSON format"

Or as a single commit if preferred (the change is small enough).
