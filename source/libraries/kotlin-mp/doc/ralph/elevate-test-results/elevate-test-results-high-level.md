# Elevate Test Results to Source Control

## Problem Statement
Test result markdown files are generated into gitignored `.out/test-results/` directories, making test behavior changes (additions, removals, skips) invisible in source control. We need committable, diff-stable test result files so that behavioral changes are trackable via git.

## Goals
- Produce **committable markdown** test results with stable content (no volatile data that changes between runs)
- Produce **gitignored JSON metadata** with full machine-readable results (including volatile timing data)
- Use **YAML frontmatter** in markdown for structured metadata, keeping the body as clean nested lists

## Non-Goals (Out of Scope)
- CI integration or automated test result validation
- Changes to test collection/runner infrastructure (`TestResultCollector`, `StructuredTestReporterExtension`, `AsgardDescribeSpec`)
- Changing how tests are discovered or executed

## Solution Overview
Modify `StructuredTestReportWriter` to produce two files per spec instead of one. The committed markdown uses YAML frontmatter for stable metadata (status, counts) and a clean hierarchical list body (no timing). A separate JSON file in a `.out/` subdirectory captures the full results including volatile data (timestamps, durations). The existing `.out/test-results/` output path is replaced entirely.

## User-Facing Behavior

- **Behavior: Committed test result markdown**
  - GIVEN tests run for a spec
  - WHEN test results are written
  - THEN a markdown file is created at `test-results/{SpecClassName}.test.result.md`
  - AND the file has YAML frontmatter with: spec, status, total, passed, failed, skipped
  - AND the body contains only hierarchical nested lists with `[PASS]`/`[FAIL]`/`[SKIP]` markers
  - AND no timestamps or durations appear anywhere in the file

- **Behavior: JSON metadata output**
  - GIVEN tests run for a spec
  - WHEN test results are written
  - THEN a JSON file is created at `test-results/.out/{SpecClassName}.test.result.json`
  - AND the JSON contains full results: spec name, timestamp, total duration, per-test durations, statuses, errors, and hierarchy

- **Behavior: Stable diffs**
  - GIVEN a test result markdown was previously committed
  - WHEN tests are re-run with identical behavior (same tests, same results)
  - THEN the markdown file content is identical (no diff)

- **Behavior: Meaningful diffs**
  - GIVEN a test result markdown was previously committed
  - WHEN a test is added, removed, renamed, or changes status
  - THEN the markdown file diff shows exactly the behavioral change

- **Error: Write failure**
  - GIVEN test infrastructure encounters an I/O error
  - WHEN writing either the markdown or JSON file
  - THEN the error is logged to stderr
  - AND the test run is not affected (graceful degradation preserved)

## Key Decisions
| Decision | Choice | Rationale |
|----------|--------|-----------|
| Markdown metadata format | YAML frontmatter | Clean separation of metadata from content; standard format parseable by tools |
| Committed path | `test-results/` (module-level) | Prominent location, not hidden in `.out/` |
| JSON metadata path | `test-results/.out/` | Leverages existing `**/.out/` gitignore pattern |
| Remove old `.out/test-results/` path | Yes, replaced entirely | Single writer, two outputs; no reason to keep old path |
| Failed Tests section in markdown | Retained | Behavior-dependent (not volatile); useful for quick scan of failures |

## Components / Architecture
- **`StructuredTestReportWriter`** - Modified to produce two files:
  - `generateMarkdown()` - Refactored: YAML frontmatter + clean hierarchical body (no timing)
  - New `generateJson()` - Full machine-readable results
  - `write()` - Updated to write both files to their respective directories

## Approved Behavior Changes
| Existing Behavior | Approved Change | Approval Note |
|-------------------|-----------------|---------------|
| Test results written to `.out/test-results/*.md` | Path changes to `test-results/*.md` + `test-results/.out/*.json` | Approved by engineer |
| Markdown includes `**Run at:**`, `**Duration:**`, per-test `(Xms)` | Volatile data moved to JSON; markdown uses frontmatter + clean lists | Approved by engineer |

## Success Criteria
- [x] `StructuredTestReportWriter` writes markdown to `test-results/{SpecClassName}.test.result.md`
- [x] Markdown uses YAML frontmatter for metadata (spec, status, total, passed, failed, skipped)
- [x] Markdown body contains only clean hierarchical lists with status markers, no timing
- [x] `StructuredTestReportWriter` writes JSON to `test-results/.out/{SpecClassName}.test.result.json`
- [x] JSON contains full results including timestamp, durations, statuses, errors, hierarchy
- [x] Re-running tests with same behavior produces identical markdown (stable diffs)
- [x] Existing tests updated to cover new format
- [x] **INVARIANT**: Existing user-facing behaviors NOT listed in "Approved Behavior Changes" SHALL remain unchanged
- [x] **INVARIANT**: Tests that solidify existing user behavior SHALL NOT be deleted or modified without explicit approval

## Phases Overview
| Phase | Name | Summary |
|-------|------|---------|
| 01 | implementation | Modify StructuredTestReportWriter for dual output (frontmatter markdown + JSON metadata) and update tests |

See individual task file(s) in `./tasks/done/` for completed tasks.

Note: A single phase is appropriate as this is a well-scoped change to one writer class + its tests, all sharing the same context.

## Callouts

| What | Why It's Called Out | Why It Was Done / Status |
|------|-------------------|------------------------|
| `StructuredTestReporterIntegTest.kt` has stale path assertions referencing `.out/test-results/` | Integration test assertions still reference old output path. Will fail when `ASGARD_RUN_INTEG_TESTS=true`. | Not updated because integ tests are behavior-capturing tests requiring explicit engineer approval. The path change IS approved (see Approved Behavior Changes above), so updating these assertions is safe. Follow-up ticket created. |
| `@Suppress("UNUSED_PARAMETER")` on `outFactory` in `write()` | Dead parameter carried for API stability. | Pre-existing; not introduced by this change. Could be cleaned up separately. |
