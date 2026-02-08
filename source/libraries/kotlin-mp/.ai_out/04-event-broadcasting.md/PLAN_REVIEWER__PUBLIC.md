# Plan Review: Phase 4 - Event Broadcasting

## Executive Summary

The PLANNER's analysis is largely sound. The recommendation to defer `SseConnectionManager` aligns with PARETO/YAGNI principles for a local-first architecture. However, there are **two issues** that need attention: (1) the sink type change has test implications that were not fully analyzed, and (2) the existing tests use `Thread.sleep` which violates project testing standards. I recommend **APPROVED WITH MINOR REVISIONS**.

---

## Critical Issues (BLOCKERS)

None identified.

---

## Major Concerns

### 1. Sink Type Change Has Test Implications

**Concern:** The PLANNER correctly identifies the deviation from d05 (`onBackpressureBuffer()` vs `directBestEffort()`), but the recommendation to "just change it" underestimates the impact.

**Evidence from `SseEventBroadcasterTest.kt`:**
```kotlin
describe("GIVEN broadcaster with no subscribers") {
    it("WHEN broadcast THEN no error occurs") {
        // This test broadcasts WITHOUT subscribers
        broadcaster.broadcast(SseStreamId.ThorgMainWebview, event)
    }
}
```

**Why this matters:**
- With `onBackpressureBuffer()`: Events are buffered even without subscribers - test passes silently
- With `directBestEffort()`: `tryEmitNext()` returns `FAIL_ZERO_SUBSCRIBER` - test still passes (no error thrown), but a warning is logged

The test behavior doesn't break, but the semantics change. The test name says "no error occurs" which remains true, but now it's "no error but a warning is logged" behavior.

**More concerning test pattern:**
```kotlin
describe("GIVEN concurrent broadcasts") {
    it("THEN broadcasts complete without error") {
        // ...
        // Comment says: "some may be lost during subscriber initialization"
        received.size shouldBeGreaterThan 0  // Not checking exact count
    }
}
```

This test explicitly acknowledges event loss may occur. With `directBestEffort()`, this is more likely.

**Suggestion:** The change is acceptable, but:
1. Update the "no subscribers" test to verify the warning IS logged (validates observability per d05)
2. Add a comment in the concurrent test explaining that `directBestEffort()` makes drops explicit

---

### 2. Tests Use `Thread.sleep` - Violates Project Standards

**Concern:** The existing `SseEventBroadcasterTest` uses `Thread.sleep(50)` and `Thread.sleep(100)` for synchronization, which violates the project standard documented in `dont_use_blind_delays.md`.

**Evidence:**
```kotlin
// From test code
Thread.sleep(50)
received shouldContainExactly listOf(event.eventId.toString())
```

**Why this is problematic:**
- Blind delays are explicitly called out as "hacks" in project documentation
- Tests should use await mechanisms or polling (e.g., `AsgardAwaitility`)
- This makes tests flaky and slow

**Suggestion:** This is **not a blocker for Phase 4 completion**, but should be tracked as technical debt. Consider:
- Use `CountDownLatch` or `CompletableDeferred` for test synchronization
- Or use `AsgardAwaitility` for polling-based assertions

---

## Simplification Opportunities (PARETO)

### PLANNER's YAGNI Assessment is Correct

I **agree** with deferring `SseConnectionManager`:

| Factor | Assessment |
|--------|------------|
| Local-first single-user | Correct - connection explosion unlikely |
| VSCode webview limits | Valid natural constraint |
| Existing protection | `onBackpressureBuffer()` (current) or explicit drops with `directBestEffort()` |
| Complexity cost | Moderate - connection tracking, thread-safety, eviction |
| Edge cases missed | None significant for local-first |

**Potential edge case the PLANNER missed:** Rapid reconnections during development/debugging could theoretically accumulate connections. However:
- HTTP/SSE connections are cleaned up on disconnect
- Browser EventSource auto-reconnects replace (not accumulate) connections
- This is a development annoyance at worst, not a production concern

**Verdict:** YAGNI assessment is sound. The 80% solution (no connection manager) delivers nearly all the value.

---

## Minor Suggestions

### 1. Acceptance Criteria Update Format

The PLANNER's proposed strikethrough format is good, but I suggest adding a "Deferred Items" section rather than inline strikethrough for cleaner tracking:

```markdown
## Acceptance Criteria (Phase 4)
- [x] SSE listeners subscribe to EventSystem
- [x] Event conversion to SSE wire format works
- [x] Heartbeat comments sent every 15 seconds
- [x] Event drops logged via tryEmitNext() failure handling

## Deferred (YAGNI for local-first)
- SseConnectionManager with max connections per endpoint
- Client-side stale detection (belongs to Phase 6)
```

### 2. Document the `onBackpressureBuffer()` to `directBestEffort()` Decision

If changing the sink type, add a brief comment explaining why:

```kotlin
private fun getOrCreateSink(streamId: SseStreamId): Sinks.Many<SseEvent> {
    return sinks.computeIfAbsent(streamId) {
        // directBestEffort per d05: explicit drops with logging,
        // no unbounded buffering risk for localhost single-client
        Sinks.many().multicast().directBestEffort()
    }
}
```

---

## Strengths

1. **Thorough current-state analysis** - PLANNER correctly identified what's already implemented
2. **Clear decision alignment check** - Cross-referenced d04 and d05 decision docs
3. **Appropriate YAGNI application** - Connection manager deferral is well-justified
4. **Minimal effort path identified** - 15-minute completion estimate is realistic
5. **Questions for stakeholder** - Appropriately deferred final decisions to human

---

## Completeness Assessment

**Is Phase 4 essentially complete?** Yes, with caveats.

| Original Criterion | Status | Notes |
|-------------------|--------|-------|
| SSE listeners subscribe to EventSystem | DONE | `SseInternalEventBridge` handles this |
| Event conversion to SSE wire format | DONE | `NoteInFocusSseEvent` conversion works |
| `SseConnectionManager` | DEFER | YAGNI - agreed |
| Max 3 connections with eviction | DEFER | YAGNI - agreed |
| Heartbeat every 15s | DONE | Verified in both controllers |
| Client-side stale detection | MOVE | Belongs to Phase 6 - agreed |

**Overlooked acceptance criteria?** None - the PLANNER covered all items.

**Plan to update acceptance criteria:** Appropriate - acceptance criteria should reflect actual scope.

---

## Verdict

- [ ] APPROVED
- [x] **APPROVED WITH MINOR REVISIONS**
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions (before marking Phase 4 complete):

1. **If changing sink type:** Update the "no subscribers" test to verify warning logging (validates observability claim in d05)

### Recommended Follow-up (can be separate task):

2. Fix `Thread.sleep` usage in `SseEventBroadcasterTest` to use proper sync primitives - this is technical debt but not blocking

### Optional (at discretion):

3. Apply the acceptance criteria formatting suggestion for cleaner tracking
4. Add inline comment explaining sink type choice

---

## Files Referenced

- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventBroadcaster.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseEventBroadcasterTest.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/doc/plan/sse/decisions_why/d05-best-effort-delivery.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/doc/plan/sse/tasks/todo/04-event-broadcasting.md`
