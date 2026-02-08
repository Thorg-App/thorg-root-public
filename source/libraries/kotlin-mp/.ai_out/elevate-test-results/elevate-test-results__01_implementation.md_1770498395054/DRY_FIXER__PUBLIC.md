# DRY FIXER: Phase 01 - Dual Output (Frontmatter Markdown + JSON Metadata)

## Status: COMPLETE

## DRY Violation Found and Fixed

### Production Code: `writeMarkdown` / `writeJson` knowledge duplication

**File:** `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/StructuredTestReportWriter.kt`

**Problem:** The `writeMarkdown` and `writeJson` private methods encoded the same knowledge in two places:

1. Ensure output directory exists (create if missing)
2. Construct file path as `{outputDir}/{specClassName}.test.result.{extension}`
3. Generate content via the appropriate generator
4. Write content to the file
5. Catch exceptions and log a warning with the same message format

The file naming convention (`{specClassName}.test.result.{ext}`) was duplicated as inline string interpolation in both methods. The directory-creation and error-handling patterns were identical. If any of these changed (naming convention, error handling strategy, directory creation approach), both methods would need to change together -- a clear sign of knowledge duplication.

**Fix:** Extracted a single `writeToFile` method that encapsulates the shared knowledge:

```kotlin
private fun writeToFile(
  outputDir: String,
  specClassName: String,
  extension: String,
  fileLabel: String,
  content: String,
): File?
```

Also extracted the duplicated file name pattern into a named constant:

```kotlin
private const val FILE_NAME_TEMPLATE_SUFFIX = ".test.result"
```

The `write()` method now calls `writeToFile` twice with different parameters (directory, extension, label, content), making the variation explicit and the shared knowledge single-sourced.

## Areas Analyzed but Not Changed

### Test Code: Repeated `generateMarkdown(results)` calls

Within each `describe("GIVEN ...")` block, multiple `it` blocks independently call `StructuredTestReportWriter.generateMarkdown(results)`. This could be extracted to a shared `val` at the `describe` level. However, this is a valid testing pattern (each `it` block is independently executable in Kotest), and the repeated call represents test isolation rather than knowledge duplication. The different `it` blocks test different aspects of the output and would change independently when new assertions are needed.

### JSON Model (`StructuredTestReportJsonModel.kt`)

Clean mapping code with no knowledge duplication. The `toJsonModel()` functions are straightforward one-to-one field mappings.

### Test Data Setup

Each `describe` block creates its own `SpecTestResults` with different characteristics (all passing, mixed, nested, empty, all skipped). These represent genuinely different test scenarios and would change independently. Not knowledge duplication.

## Verification

- Compilation: `./gradlew asgardTestTools:compileKotlinJvm asgardTestTools:compileTestKotlinJvm` -- BUILD SUCCESSFUL
- Tests: `./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.structured_reporter.StructuredTestReportWriterTest"` -- BUILD SUCCESSFUL (all 27 tests pass)
