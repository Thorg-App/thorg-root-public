# Plan Review: Phase 01 - Dual Output (Frontmatter Markdown + JSON Metadata)

## VERDICT: APPROVE_WITH_MINOR_ADJUSTMENTS

## Summary

The plan is well-structured, accurate in its assumptions, and aligns closely with the approved high-level design. It correctly identifies the three files to touch, the phased approach is logical, and the testing strategy is thorough. There are a few minor issues and one concern worth addressing, but nothing blocks implementation.

---

## Feedback Points

### 1. MAJOR: `write()` method uses `System.err.println` in `commonMain` -- must remain JVM-only or use expect/actual

**Current state:** `StructuredTestReportWriter.kt` lives in `commonMain` and uses `System.err.println` (line 51 of source). This works today because `asgardTestTools` is JVM-only (confirmed: no `jsMain`/`jsTest` directories, and the base build plugin comments "asgardTestTools is JVM-only").

**Risk:** The plan proposes keeping the code in `commonMain` and adding more JVM-specific I/O (`File`, `directory`, `mkdirs`, `writeText`). These already exist in the current code via `com.asgard.core.file.File` which appears to be a platform abstraction. This is fine as long as the assumption holds.

**Verdict:** Not a blocker. The plan correctly identifies "asgardTestTools is JVM-only" as a confirmed assumption. The existing code already uses these JVM constructs in `commonMain` with the same reliance. No action needed beyond awareness.

### 2. MINOR: Plan says "Remove the `## All Tests` header" (Phase A, step 4) -- verify this is intentional

The current markdown has `## All Tests` as a section header before the hierarchical list. The plan proposes removing it. Without this header, the body after frontmatter and Failed Tests section would have an unlabeled hierarchical list.

**Suggestion:** Consider keeping `## All Tests` or replacing with a simpler `## Tests` header for readability. However, the high-level design says "body contains only hierarchical nested lists with status markers", so removal is arguably aligned with the design intent. This is a readability preference, not a correctness issue.

**Recommendation for implementor:** Follow the plan as-is (remove the header). The frontmatter already conveys structure. If the human engineer finds it hard to scan, they can request it back.

### 3. MINOR: Plan proposes `total: {totalCount}` using `results.results.size` -- there is already a cleaner expression

The plan says to use `results.results.size` for the total count. This is correct and KISS-compliant. However, for consistency with `passedCount`/`failedCount`/`skippedCount` (which are computed properties on `SpecTestResults`), the implementor could also use `results.passedCount + results.failedCount + results.skippedCount` -- though `results.results.size` is simpler and correct. No change needed.

### 4. MINOR: JSON model `fullPath` field -- consider naming alignment

The plan proposes `TestResultEntryJson.fullPath: List<String>`. This correctly mirrors `TestResultEntry.fullPath`. Good alignment.

### 5. MINOR: Plan proposes quoting the `spec` value in frontmatter for safety

The plan says: "Always quote the `spec` value for safety: `spec: "com.example.MySpec"`". This is a good defensive practice since YAML interprets unquoted colons/special chars. However, fully-qualified class names should never contain YAML-problematic characters (only dots, dollar signs for nested classes). Dollar signs in YAML are safe without quoting.

**Recommendation:** Quote it anyway as the plan proposes. Defensive and costs nothing.

### 6. MINOR: Suggested commit points could be simplified

The plan suggests 3 potential commit points (A+B, C, D+E). Given this is a focused change to one class + one new file + test updates, a single commit is cleanest. The plan acknowledges this: "Or as a single commit if preferred (the change is small enough)."

**Recommendation for implementor:** Single commit is fine for this scope.

### 7. NIT: The `---` separator after Failed Tests section (line 84 in current source)

The plan says "remove the `---` separator after it (line 84) since frontmatter already provides visual separation at the top." This is correct -- having `---` in the body could be confused with YAML frontmatter delimiters by some markdown parsers.

### 8. NIT: `Json` instance reuse

Plan says: "The `Json` instance should be a `companion object` / top-level val for reuse." Since `StructuredTestReportWriter` is already an `object`, a private val at the top of the object body is the natural place. No companion object needed.

**Inline adjustment:** Use a private val inside the `object StructuredTestReportWriter` scope, not a companion object.

### 9. NIT: `internal` visibility for JSON model classes

Plan says "Mark with `internal` visibility." This is correct -- these DTOs are implementation details of the reporter. They need to be `internal` (not `private` since they're in a separate file), and `internal` to the module is appropriate since only tests within the same module need to access them for assertions.

---

## Simplification Opportunities (PARETO)

None identified. The plan is already lean:
- No new dependencies (uses existing `kotlinx.serialization`)
- No changes to domain model (`SpecTestResults`, `TestResultEntry`)
- No changes to test infrastructure (`AsgardDescribeSpec`, `TestResultCollector`)
- Single new file (`StructuredTestReportJsonModel.kt`) is justified for `@Serializable` DTOs
- The `toJsonModel()` extension is a clean mapping function

---

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| YAML frontmatter breaks some markdown tool | Low | Low | YAML frontmatter is a standard format (Jekyll, Hugo, etc.) |
| `kotlinx.serialization` plugin not applied to `asgardTestTools` | None | N/A | Verified: `buildlogic.kotlin-multiplatform` applies it to all subprojects (line 19 of plugin) |
| JSON file write failure blocks markdown write | None | N/A | Plan explicitly addresses independent error handling |
| Existing test assertions break in unexpected ways | Low | Low | Plan maps each existing test to its required assertion change |

---

## Alignment with High-Level Design

All success criteria from the approved high-level design are covered:

| High-Level Criterion | Plan Coverage |
|---------------------|---------------|
| Markdown to `test-results/{SpecClassName}.test.result.md` | Phase C, step 2 |
| YAML frontmatter with spec, status, total, passed, failed, skipped | Phase A, step 1 |
| Clean hierarchical lists, no timing | Phase A, steps 4-5 |
| JSON to `test-results/.out/{SpecClassName}.test.result.json` | Phase C, step 2 |
| JSON with full data | Phase B |
| Stable diffs | Phase D, step 4 (stability test) |
| Graceful error handling | Phase C, step 2 |
| Existing tests updated | Phase D, steps 1-2 |
| New tests for JSON | Phase D, step 3 |
| No changes to `TestResultCollector`/`AsgardDescribeSpec` | Explicitly stated in section 2 |

No deviations from the approved high-level design were found.

---

## Strengths

- **Thorough assumption verification**: The plan confirms every technical assumption (serialization dependency, gitignore pattern, JVM-only module, caller behavior).
- **Clear phasing**: Each phase has a focused goal, explicit file references, and verification steps.
- **Test plan is detailed**: Maps every existing test to its required change, not just "update tests."
- **Correct separation of JSON DTOs**: Using `@Serializable` mirror classes avoids polluting the domain model with serialization concerns.
- **Error handling strategy is sound**: Independent write failures with graceful degradation.

---

## Signal

**PLAN_ITERATION can be skipped.** The plan is ready for implementation. The minor adjustments noted above can be applied inline by the implementor without a plan revision cycle.
