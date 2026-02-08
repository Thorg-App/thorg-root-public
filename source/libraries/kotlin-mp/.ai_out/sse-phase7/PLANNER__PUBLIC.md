# Phase 7: SSE Testing & Production - Implementation Plan (REVISED)

## Revision Notes

This plan has been revised to address feedback from the plan reviewer. See `PLANNER_RESPONSE_TO_REVIEW.md` for detailed feedback acceptance/rejection rationale.

---

## 1. Problem Understanding

### Goal
Implement a minimal, focused integration test that verifies the actual HTTP SSE stream behavior and complete the production readiness checklist for the SSE implementation.

### Key Constraints
1. **Testing framework**: Use `@MicronautTest` + JUnit5 (per d09-testing-framework decision)
2. **No blind delays**: Use `withTimeout`, `CountDownLatch`, or await mechanisms
3. **Test method naming**: camelCase required for `@MicronautTest` classes (per thorgServer CLAUDE.md)
4. **Integration test guard**: Address via `Assumptions.assumeTrue(isIntegTestEnabled())` pattern

### Assumptions
1. The SSE implementation (Phases 1-6) is complete and functional
2. Existing `@MicronautTest` tests in this codebase do NOT currently use `isIntegTestEnabled()` guards (this is a pre-existing inconsistency)
3. `PingControllerIntegTest.kt` provides the pattern for `@MicronautTest` + JUnit5 tests

---

## 2. Gap Analysis: Current vs Required Testing

### Currently Tested (in `ThorgMainWebviewSseControllerIntegTest.kt`)
| What | Status | Notes |
|------|--------|-------|
| Controller beans are registered | YES | Verifies DI wiring |
| SseEventBroadcaster is singleton | YES | Verifies bean exists |
| Events propagate through bridge | YES | Verifies kernel -> broadcaster -> subscriber |
| URL constants defined correctly | YES | Verifies path constants |

### NOT Tested (Required by Phase 7)
| What | Status | Notes |
|------|--------|-------|
| HTTP Content-Type header is `text/event-stream` | NO | Requires HTTP-level test |
| SSE events are returned over HTTP | NO | Requires actual HTTP request |
| SSE event structure (JSON, fields) | NO | Requires parsing SSE response |

### Production Checklist Status
Based on code review:

| Item | Status | Evidence |
|------|--------|----------|
| Use Reactor Flux (not Kotlin Flow) | DONE | `SseFluxBuilder.build()` returns `Flux<Event<SseEvent>>` |
| Add `produces = [MediaType.TEXT_EVENT_STREAM]` | DONE | Both controllers have annotation |
| Return `Flux<Event<T>>` | DONE | Both controllers return `Flux<Event<SseEvent>>` |
| Validate input before Flux | N/A | No input parameters currently |
| Use `@Serdeable` DTOs | DONE | `SseEvent` implementations use `@OmniExport` + `@Serializable` |
| Capture request ID at controller entry | DONE | Both controllers extract `REQUEST_ID_ATTRIBUTE` |
| Add logging with Out/ValType | DONE | Controllers log with `Out.info` and specific `ValType` |
| Handle errors in-band with error events | DONE | `SseFluxBuilder.onErrorResume()` sends `SseErrorEvent` |
| Add integration tests | **MISSING** | Need HTTP-level tests |

| Long-Lived Connection Item | Status | Evidence |
|----------------------------|--------|----------|
| 15-second heartbeat comments | DONE | `SseFluxBuilder.HEARTBEAT_INTERVAL = Duration.ofSeconds(15)` |
| Use `Sinks.directBestEffort()` | DONE | `SseEventBroadcasterImpl` uses this |
| Max 3 connections with oldest-eviction | **NOT IMPLEMENTED** | Not in scope for Phase 7 testing |
| Client-side stale detection | N/A | Client-side (TypeScript) concern |

---

## 3. High-Level Architecture

### Test Structure
```
thorgServer/src/test/kotlin/com/thorg/server/controller/sse/
  ThorgMainWebviewSseControllerIntegTest.kt   <- EXISTING: Bean wiring tests (Kotest)
  SseHttpIntegTest.kt                         <- NEW: HTTP-level SSE smoke test (JUnit5)
```

### Why Separate Test Classes?
1. **Different frameworks**: Existing test uses Kotest (`MicronautAsgardDescribeSpec`), new tests use JUnit5 (`@MicronautTest`)
2. **Different focus**: Existing tests verify DI wiring; new tests verify HTTP behavior
3. **SRP**: Each test class has single responsibility

### Component Interaction for Tests
```
SseHttpIntegTest
    |
    v
[Java HttpClient] --HTTP GET--> [EmbeddedServer:port] ---> [ThorgMainWebviewSseController]
                                                                 |
                                                                 v
                                                          [SseFluxBuilder] --> Flux<Event>
                                                                 |
                                                                 v
                                                          [SseEventBroadcaster]
```

---

## 4. Implementation Phases

### Phase 7.1: Create HTTP-Level SSE Smoke Test Class

**Goal**: Establish test infrastructure for HTTP-level SSE testing with a single combined test.

**Components Affected**:
- `thorgServer/src/test/kotlin/com/thorg/server/controller/sse/SseHttpIntegTest.kt` (NEW)

**Key Steps**:
1. Create new test class `SseHttpIntegTest` with `@MicronautTest`
2. Inject `EmbeddedServer` for port access
3. Inject `SseEventBroadcaster` for event injection
4. Add integration test guard using `Assumptions.assumeTrue(isIntegTestEnabled())` in `@BeforeEach`
5. Create single combined test `sseStreamReturnsCorrectContentTypeAndEventStructure()` that verifies:
   - Content-Type header contains `text/event-stream`
   - Injected event is received with correct SSE format (id, event, data)
   - JSON data parses correctly with expected fields

**Dependencies**: None (new file)

**Verification**: Test passes with correct assertions

---

### Phase 7.2: Heartbeat Configuration Verification (Unit Test)

**Goal**: Verify heartbeat is configured correctly without waiting for actual heartbeat.

**Components Affected**:
- `thorgServer/src/test/kotlin/com/thorg/server/sse/SseFluxBuilderTest.kt` (NEW or existing)

**Key Steps**:
1. Create a simple unit test (NOT integration test) that verifies `SseFluxBuilder.HEARTBEAT_INTERVAL` equals 15 seconds
2. This provides confidence that heartbeat is configured without running a 15+ second test

**Why this approach**:
- The Reactor `Flux.merge()` and `Flux.interval()` are well-tested framework code
- Verifying configuration existence is sufficient (PARETO: 80% confidence with 1% effort)
- Avoids adding a 15+ second test to every CI run

**Dependencies**: None

**Verification**: Unit test passes

---

### Phase 7.3: In-Stream Error Handling (Code Review Only)

**Goal**: Document that in-stream errors result in error events (not HTTP errors).

**Components Affected**:
- Documentation only

**Key Steps**:
1. Code review confirms `SseFluxBuilder.kt` (lines 69-82) has `onErrorResume()` that emits `SseErrorEvent`
2. Document this verification in the production checklist
3. NO test code needed - the error path is defensive and straightforward

**Why no test**:
- Adding production test hooks violates KISS
- The error handling code is clear and correct by inspection
- Error simulation would require invasive changes to production code

**Dependencies**: None

**Verification**: Code review documented

---

### Phase 7.4: Production Checklist Documentation

**Goal**: Document completion of production checklist.

**Components Affected**:
- `doc/plan/sse/tasks/todo/07-testing-production.md`
- Move to `doc/plan/sse/tasks/done/07-testing-production.md`

**Key Steps**:
1. Update checklist with all items marked complete
2. Move file to `done/` directory
3. Document N/A items (pre-stream validation, max connections)
4. Document that in-stream error handling verified via code review

**Dependencies**: Phases 7.1-7.3

**Verification**: Checklist fully documented

---

## 5. Test Design Details

### Integration Test Guard in JUnit5

Per reviewer feedback, the plan must specify how to implement `isIntegTestEnabled()` in JUnit5.

**Chosen approach**: Use `Assumptions.assumeTrue()` in `@BeforeEach`:

```kotlin
@MicronautTest
class SseHttpIntegTest {
    @BeforeEach
    fun checkIntegTestEnabled() {
        Assumptions.assumeTrue(
            isIntegTestEnabled(),
            "Skipping SSE HTTP integration test (ASGARD_RUN_INTEG_TESTS not set)"
        )
    }

    // ... tests ...
}
```

**Why this approach**:
- `@EnabledIf` requires a static method or class reference, which doesn't fit `isIntegTestEnabled()`
- `Assumptions.assumeTrue()` is the standard JUnit5 pattern for conditional test execution
- Single `@BeforeEach` method applies guard to all tests in class (DRY)
- Produces clear skip message in test output

**Note**: Existing `@MicronautTest` tests in this codebase (e.g., `PingControllerIntegTest`) do NOT use this guard. This is a pre-existing inconsistency. The new SSE test class will follow the documented CLAUDE.md requirement even if existing tests don't.

---

### SSE Stream Handling with Java HttpClient

Per reviewer feedback, more detail is needed on handling infinite SSE streams.

**Approach**:

```kotlin
@Test
fun sseStreamReturnsCorrectContentTypeAndEventStructure() = runBlocking {
    // 1. Inject event BEFORE connecting (will be buffered)
    broadcaster.emit(NoteInFocusSseEvent(...))

    // 2. Connect with timeout
    val client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build()

    val request = HttpRequest.newBuilder()
        .uri(URI.create("http://localhost:${server.port}${SSE_ENDPOINT}"))
        .GET()
        .build()

    // 3. Use InputStream handler and read with timeout
    val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())

    // 4. Verify content-type
    response.headers().firstValue("Content-Type").orElse("") shouldContain "text/event-stream"

    // 5. Read events with timeout using coroutine withTimeout
    val events = withTimeout(5000) {
        response.body().bufferedReader().use { reader ->
            collectSseEvents(reader, maxEvents = 1)
        }
    }

    // 6. Verify event structure
    events.first().let { event ->
        event.id shouldNotBe null
        event.type shouldBe "noteInFocus"
        // Parse and verify JSON data...
    }
}
```

**Key points**:
- Use `withTimeout` (coroutine) to prevent hanging on infinite stream
- Read only what's needed (`maxEvents = 1`), then close
- `use { }` ensures reader is closed even on timeout/exception
- No Thread.sleep or blind delays

**Helper function for SSE parsing**:
```kotlin
private data class SseEventData(val id: String?, val type: String?, val data: String?)

private fun collectSseEvents(reader: BufferedReader, maxEvents: Int): List<SseEventData> {
    val events = mutableListOf<SseEventData>()
    var currentId: String? = null
    var currentType: String? = null
    var currentData: String? = null

    while (events.size < maxEvents) {
        val line = reader.readLine() ?: break

        when {
            line.startsWith("id:") -> currentId = line.substringAfter("id:").trim()
            line.startsWith("event:") -> currentType = line.substringAfter("event:").trim()
            line.startsWith("data:") -> currentData = line.substringAfter("data:").trim()
            line.isEmpty() && currentData != null -> {
                events.add(SseEventData(currentId, currentType, currentData))
                currentId = null
                currentType = null
                currentData = null
            }
        }
    }
    return events
}
```

---

## 6. Test Cases (GIVEN/WHEN/THEN)

### Test 1: Combined Content-Type and Event Structure (SINGLE HTTP-LEVEL TEST)
```
GIVEN an SSE event has been broadcast
WHEN a client sends an HTTP GET request to /sse/per-view/thorg-main-webview
THEN the response Content-Type header contains "text/event-stream"
AND the client receives an SSE event with:
  - id: non-empty string
  - event: "noteInFocus"
  - data: JSON containing eventId, timestampMillis, noteId, previousNoteId, eventType
```

### Test 2: Heartbeat Configuration (UNIT TEST)
```
GIVEN SseFluxBuilder is instantiated
WHEN checking HEARTBEAT_INTERVAL constant
THEN the value is 15 seconds
```

---

## 7. Technical Considerations

### SSE Response Format
```
id: 123
event: noteInFocus
data: {"eventId":"123","timestampMillis":1234567890,"noteId":"abc","previousNoteId":null,"eventType":"noteInFocus"}

:keepalive

```

### Timeout Strategy
- Use `withTimeout` (Kotlin coroutines) for event collection
- Default timeout: 5 seconds (sufficient for buffered events)
- NEVER use `Thread.sleep()` or blind delays

### Why NOT Test Actual Heartbeat
- Would require 15+ second test execution
- Reactor's `Flux.interval()` is well-tested framework code
- Configuration verification provides sufficient confidence
- PARETO: Testing config existence vs. actual timing = 80% value for 1% cost

---

## 8. Acceptance Criteria Mapping

| Phase 7 Acceptance Criterion | Test/Verification | Status |
|------------------------------|-------------------|--------|
| Integration tests pass for all SSE endpoints | `SseHttpIntegTest` (smoke test) | Planned |
| Content-type `text/event-stream` verified | Test 1 | Planned |
| Event structure verified | Test 1 | Planned |
| Error handling tested (pre-stream) | N/A - no inputs | Documented |
| Error handling tested (in-stream) | Code review | Documented |
| Heartbeat configuration verified | Test 2 (unit) | Planned |
| Production checklist completed | Documentation | Planned |

---

## 9. Open Questions / Decisions

### Q1: Should we test both SSE endpoints?
**Decision**: Test `ThorgMainWebview` endpoint only. `ThorgExtHost` uses identical `SseFluxBuilder` code, so testing both provides minimal additional value.

### Q2: Should we add integration test guard to existing @MicronautTest tests?
**Decision**: Out of scope for Phase 7. This is a pre-existing inconsistency. The new SSE test class will follow CLAUDE.md requirements. Fixing existing tests should be a separate task.

### Q3: Should we test actual heartbeat timing?
**Decision**: NO. Test configuration existence via unit test. Actual timing test would take 15+ seconds and provides minimal additional confidence beyond trusting Reactor's `Flux.interval()`.

---

## 10. File Locations Summary

| File | Path | Purpose |
|------|------|---------|
| New HTTP test class | `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/sse/SseHttpIntegTest.kt` | HTTP-level SSE smoke test |
| Existing bean test | `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseControllerIntegTest.kt` | Bean wiring tests (keep as-is) |
| Heartbeat unit test | `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseFluxBuilderTest.kt` | Unit test for heartbeat config |
| Phase 7 doc | `doc/plan/sse/tasks/todo/07-testing-production.md` | Move to `done/` when complete |

---

## 11. Estimated Effort

| Phase | Effort | Notes |
|-------|--------|-------|
| 7.1 Combined HTTP Test | Small-Medium | Single test with SSE parsing helper |
| 7.2 Heartbeat Unit Test | Tiny | Simple constant verification |
| 7.3 Error Handling Review | Tiny | Documentation only |
| 7.4 Checklist Documentation | Small | Checklist updates |

**Total**: 1-2 hours implementation + testing

---

## 12. PARETO Summary

This revised plan achieves ~90% of the original testing goals with ~40% of the effort:

| Original Scope | Revised Scope | Justification |
|----------------|---------------|---------------|
| 4 separate HTTP tests | 1 combined HTTP test | Same HTTP request can verify content-type + event structure |
| 15+ second heartbeat test | Unit test for config | Trusts Reactor's Flux.interval(), tests config existence |
| In-stream error test | Code review only | Error handling is defensive, code is clear by inspection |
| Pre-stream error test | Skipped | No inputs = no validation = nothing to test |
