# Phase 01: Dual Output - Frontmatter Markdown + JSON Metadata

## Objective
Modify `StructuredTestReportWriter` to produce two files per spec: a committable markdown file with YAML frontmatter and clean body (no volatile data), and a gitignored JSON metadata file with full results.

## Prerequisites
- None (first and only phase)

## Scope
### In Scope
- Refactor `StructuredTestReportWriter.generateMarkdown()` to produce YAML frontmatter + clean body
- Add `generateJson()` method for machine-readable output
- Update `write()` to produce both files at new paths
- Remove old `OUTPUT_DIR = ".out/test-results"` constant
- Update all existing tests in `StructuredTestReportWriterTest` to validate new format
- Add tests for JSON output

### Out of Scope
- Changes to `TestResultCollector`, `StructuredTestReporterExtension`, or `AsgardDescribeSpec`
- CI integration
- Any changes to how tests are collected or run

## Implementation Guidance

### File: `StructuredTestReportWriter.kt`

**Constants:**
- Replace `OUTPUT_DIR = ".out/test-results"` with:
  - `MARKDOWN_OUTPUT_DIR = "test-results"` (committed)
  - `METADATA_OUTPUT_DIR = "test-results/.out"` (gitignored via `**/.out/`)

**`generateMarkdown(results: SpecTestResults): String`** - Refactor to:
- YAML frontmatter block (`---` delimited) with fields:
  - `spec`: fully qualified class name
  - `status`: PASSED/FAILED/SKIPPED
  - `total`: total test count
  - `passed`: passed count
  - `failed`: failed count
  - `skipped`: skipped count
- Body: Failed Tests section (if any) + All Tests hierarchical list
- **Remove** from body: `**Run at:**`, `**Duration:**`, `**Status:**`, `**Tests:**` header lines
- **Remove** from test entries: `(Xms)` duration suffix
- Keep: `[PASS]`/`[FAIL]`/`[SKIP]` status markers, hierarchical structure, error messages

**`generateJson(results: SpecTestResults): String`** - New method:
- Full mirror of `SpecTestResults` as JSON
- Include: specClassName, timestamp (ISO8601), totalDurationMs, overallStatus, counts
- Include per-test: testName, fullPath, status, durationMs, errorMessage
- Use `kotlinx.serialization` if available in the module, otherwise manual StringBuilder-based JSON construction
  - Check what serialization libs are available in `asgardTestTools` before choosing approach

**`write(results: SpecTestResults, outFactory: OutFactory?): File?`** - Update to:
- Write markdown to `MARKDOWN_OUTPUT_DIR/{specClassName}.test.result.md`
- Write JSON to `METADATA_OUTPUT_DIR/{specClassName}.test.result.json`
- Create both directories if needed
- Return the markdown file (primary output)
- Maintain graceful error handling for both writes

### Tests: `StructuredTestReportWriterTest.kt`

- Update markdown generation tests to expect YAML frontmatter format
- Update assertions to verify no timestamps or durations in markdown body
- Verify `(Xms)` is absent from test entries in markdown
- Add tests for `generateJson()` output structure and content
- Add test verifying stable output (same input produces identical markdown)

## Acceptance Criteria
- [ ] `StructuredTestReportWriter` writes markdown to `test-results/{SpecClassName}.test.result.md`
- [ ] Markdown has YAML frontmatter with: spec, status, total, passed, failed, skipped
- [ ] Markdown body has clean hierarchical lists - no timestamps, no durations
- [ ] Failed Tests section still appears when there are failures (in body, not frontmatter)
- [ ] JSON written to `test-results/.out/{SpecClassName}.test.result.json`
- [ ] JSON contains full data: timestamp, durations, statuses, errors, hierarchy
- [ ] `write()` returns the markdown file path
- [ ] Error handling remains graceful (stderr logging, no test failures on I/O errors)
- [ ] All existing tests updated and passing
- [ ] New tests cover JSON generation
- [ ] Build passes: `./gradlew asgardTestTools:compileKotlinJvm asgardTestTools:compileTestKotlinJvm`

## Notes
- The `SpecTestResults.timestamp` and `TestResultEntry.duration` fields remain unchanged - they're still collected and passed through, just routed to JSON instead of markdown.
- The `toIcon()` extension function stays as-is (used in markdown body).
- Check `asgardTestTools` module dependencies for serialization library availability before implementing JSON generation.
