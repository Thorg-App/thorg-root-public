# Plan Review: Phase 7 - SSE Testing & Production

## Executive Summary

The plan is well-structured and demonstrates good understanding of the existing codebase and constraints. It correctly identifies the gap between current bean-wiring tests and the required HTTP-level SSE tests. However, there is one critical issue regarding test framework choice and a few major concerns about test design that need addressing before implementation.

## Critical Issues (BLOCKERS)

### 1. Missing Integration Test Guard in New Test Class

- **Issue:** The plan proposes a new `SseHttpIntegTest` class using `@MicronautTest` + JUnit5 but does not address how to implement the `isIntegTestEnabled()` guard that is required per CLAUDE.md.
- **Impact:** Integration tests would run unconditionally, potentially breaking CI when `ASGARD_RUN_INTEG_TESTS` is not set.
- **Recommendation:** The plan must specify how to implement the integration test guard in JUnit5. Options:
  - Use `@EnabledIf` annotation with a condition that checks `isIntegTestEnabled()`
  - Use `Assumptions.assumeTrue(isIntegTestEnabled())` at the start of each test
  - Create a base class `MicronautIntegTestBase` that handles this

**Reference:** Existing `ThorgMainWebviewSseControllerIntegTest.kt` (line 25) uses `.config(enabledIf = { isIntegTestEnabled() })` - the JUnit5 equivalent must be documented.

## Major Concerns

### 1. Heartbeat Test is Problematic (15+ seconds)

- **Concern:** The heartbeat test (Phase 7.4) will take 15+ seconds to execute. This violates the spirit of fast unit tests and will significantly slow down CI.
- **Why:** While technically correct (heartbeats are at 15-second intervals), running this test on every CI build is wasteful.
- **Suggestion:** Mark this test with a separate category or annotation (e.g., `@Tag("slow")`) and exclude it from the default test run. Alternatively, make the heartbeat interval configurable for tests (inject a shorter interval).

**Better PARETO alternative:** Verify heartbeat configuration exists (unit test the `HEARTBEAT_INTERVAL` constant) rather than actually waiting for one. The Flux merge logic is standard Reactor - trusting it works is reasonable.

### 2. Java HttpClient for SSE is Complex

- **Concern:** Using raw `java.net.http.HttpClient` with `BodyHandlers.ofInputStream()` for streaming SSE responses requires manual thread management and careful resource cleanup.
- **Why:** SSE is an infinite stream. The plan mentions "avoid reading entire response" but doesn't detail the implementation, which is non-trivial.
- **Suggestion:** Consider using Micronaut's `HttpClient` with reactive types, or document the exact approach for:
  - Starting the stream in a background thread
  - Collecting events with timeout
  - Properly closing the connection
  - Avoiding resource leaks

### 3. Missing Verification for `PingControllerIntegTest` Consistency

- **Concern:** The plan references `PingControllerIntegTest` as the pattern but does not note that this test is MISSING the `isIntegTestEnabled()` guard.
- **Why:** Following a flawed pattern will propagate the issue.
- **Suggestion:** Either fix `PingControllerIntegTest` first, or note this deviation and implement the guard in the new test class.

## Simplification Opportunities (PARETO)

### 1. Skip In-Stream Error Test

- **Current approach (Phase 7.5):** Three options discussed, recommending code review + graceful completion test
- **Simpler alternative:** Just document via code review that `onErrorResume` exists and emits `SseErrorEvent`. The error path is defensive and the code is straightforward enough to verify by inspection.
- **Value:** Avoids test complexity for low-probability error paths. The existing `onErrorResume` in `SseFluxBuilder.kt` (lines 69-82) is clear and correct.

### 2. Combine Content-Type and Event Structure Tests

- **Current approach:** Separate tests for content-type (7.2) and event structure (7.3)
- **Simpler alternative:** A single test can verify content-type AND event structure in one HTTP request. The GIVEN/WHEN is identical.
- **Value:** Reduces test setup overhead and execution time.

### 3. Re-evaluate Need for HTTP-Level Testing

- **Question:** The existing `ThorgMainWebviewSseControllerIntegTest` already verifies:
  - Controllers are wired
  - Events propagate from kernel to broadcaster to subscriber

  The only untested part is the HTTP layer (Micronaut's SSE serialization). Is this worth a new test class?
- **PARETO perspective:** Micronaut's SSE support is well-tested by the framework. A single "smoke test" verifying content-type and one event structure may be sufficient rather than the comprehensive suite proposed.

## Minor Suggestions

1. **Test naming:** The plan uses `sseStreamReturnsTextEventStreamContentType()` which is correct for JUnit5. Good.

2. **SSE parsing helper:** Consider extracting the SSE parsing logic into a reusable `SseTestHelper` class if it will be used across tests.

3. **Phase 7.6 SKIP decision:** Good call on skipping pre-stream error handling test since there are no input parameters. Well-reasoned.

4. **Documentation:** The plan mentions moving `07-testing-production.md` to `done/` - ensure the checklist in that file is updated to reflect actual implementation status.

## Strengths

1. **Thorough gap analysis:** Section 2 clearly identifies what is tested vs. what needs testing. The production checklist status table is excellent.

2. **Good understanding of constraints:** The plan correctly identifies:
   - JUnit5 requirement for `@MicronautTest`
   - No blind delays rule
   - camelCase naming requirement

3. **SRP adherence:** Keeping existing Kotest tests separate from new JUnit5 tests is correct.

4. **Correct architecture diagram:** Section 3's component interaction diagram accurately shows the test flow.

5. **Reasonable scoping decisions:**
   - Testing only one endpoint (ThorgMainWebview) since both use identical SseFluxBuilder
   - Skipping pre-stream error test (no inputs)
   - Documenting rather than adding test hooks for error simulation

6. **Accurate code review:** The production checklist status reflects actual implementation state based on `SseFluxBuilder.kt`.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **MUST:** Add explicit guidance on implementing integration test guards in JUnit5 (the critical blocker)

2. **SHOULD:** Reconsider the heartbeat test approach - either:
   - Make it a separate slow-test category
   - Test configuration existence rather than actual timing
   - Justify why 15+ second test is acceptable for CI

3. **SHOULD:** Provide more detail on the SSE streaming test implementation - how exactly will the infinite stream be handled?

### Ready for Implementation

**No** - Address the critical issue (test guards) and the heartbeat test concern before proceeding.

---

## Appendix: Key Files Referenced

| File | Path |
|------|------|
| Plan under review | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/.ai_out/sse-phase7/PLANNER__PUBLIC.md` |
| Original requirements | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/doc/plan/sse/tasks/todo/07-testing-production.md` |
| Existing SSE integ tests | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseControllerIntegTest.kt` |
| Test infrastructure (Kotest) | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/MicronautAsgardDescribeSpec.kt` |
| Pattern for JUnit5 tests | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/PingControllerIntegTest.kt` |
| SseFluxBuilder implementation | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseFluxBuilder.kt` |
| Testing framework decision | `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/doc/plan/sse/decisions_why/d09-testing-framework.md` |
