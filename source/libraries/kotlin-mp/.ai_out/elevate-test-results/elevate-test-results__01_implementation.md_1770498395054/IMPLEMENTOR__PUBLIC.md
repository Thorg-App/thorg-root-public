# IMPLEMENTOR PUBLIC: Phase 01 - Dual Output (Frontmatter Markdown + JSON Metadata)

## Status: COMPLETE

## Summary

Modified `StructuredTestReportWriter` to produce two files per spec instead of one:

1. **Committable markdown** (`test-results/{SpecClassName}.test.result.md`) with YAML frontmatter containing stable metadata and a clean hierarchical body with no volatile data (no timestamps, no durations).

2. **Gitignored JSON** (`test-results/.out/{SpecClassName}.test.result.json`) with full machine-readable results including timestamps and per-test durations.

## Files Changed

| File | Action | Description |
|------|--------|-------------|
| `asgardTestTools/src/commonMain/kotlin/.../structured_reporter/StructuredTestReportWriter.kt` | MODIFIED | Refactored `generateMarkdown()` to YAML frontmatter + clean body; added `generateJson()`; updated `write()` for dual output with independent error handling; replaced `OUTPUT_DIR` with `MARKDOWN_OUTPUT_DIR` + `METADATA_OUTPUT_DIR` |
| `asgardTestTools/src/commonMain/kotlin/.../structured_reporter/StructuredTestReportJsonModel.kt` | CREATED | `@Serializable` JSON DTOs (`SpecTestResultsJson`, `TestResultEntryJson`) with `toJsonModel()` mapping function |
| `asgardTestTools/src/jvmTest/kotlin/.../structured_reporter/StructuredTestReportWriterTest.kt` | MODIFIED | Updated existing markdown tests for frontmatter format; added frontmatter structure tests; added no-volatile-data tests; added no-old-header tests; added JSON generation tests; added stability test |

## Key Decisions

1. **Json instance**: Used `private val jsonSerializer` at object level (not companion object), per reviewer feedback that `StructuredTestReportWriter` is already an `object`.

2. **JSON model visibility**: Both DTOs marked `internal` -- accessible from test code within the same module for deserialization assertions but not exposed as public API.

3. **Spec value quoting**: Always quoted the `spec` frontmatter value (`spec: "ClassName"`) for YAML safety, as recommended by plan.

4. **`## All Tests` header removed**: Frontmatter provides the structural context; the hierarchical list follows directly after frontmatter (or after Failed Tests section if present).

5. **`---` separator after Failed Tests removed**: Prevents confusion with YAML frontmatter delimiters in markdown parsers.

## Test Results

- All 27 tests in `StructuredTestReportWriterTest` pass
- Full module test (`asgardTestTools:jvmTest`) passes
- No deviations from the approved plan

## Acceptance Criteria Met

- [x] Markdown written to `test-results/{SpecClassName}.test.result.md`
- [x] YAML frontmatter with: spec, status, total, passed, failed, skipped
- [x] Markdown body: clean hierarchical lists, no timestamps, no durations
- [x] Failed Tests section present when there are failures
- [x] JSON written to `test-results/.out/{SpecClassName}.test.result.json`
- [x] JSON contains full data: timestamp, durations, statuses, errors, hierarchy
- [x] `write()` returns the markdown file path
- [x] Independent error handling for markdown and JSON writes
- [x] All existing tests updated and passing
- [x] New tests cover JSON generation, stability, and no-volatile-data invariants
- [x] Old `OUTPUT_DIR = ".out/test-results"` constant removed
- [x] `MARKDOWN_OUTPUT_DIR = "test-results"`, `METADATA_OUTPUT_DIR = "test-results/.out"`
- [x] Build passes: `./gradlew asgardTestTools:compileKotlinJvm asgardTestTools:compileTestKotlinJvm`
