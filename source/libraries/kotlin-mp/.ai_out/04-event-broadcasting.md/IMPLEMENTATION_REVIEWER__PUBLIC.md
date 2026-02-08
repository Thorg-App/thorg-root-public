# Phase 4: Event Broadcasting - Implementation Review

## Summary

The implementation changes the sink type from `onBackpressureBuffer()` to `directBestEffort()` in `SseEventBroadcaster`, updates tests to verify the new behavior, and updates acceptance criteria documentation. The changes are aligned with d05 decision document rationale.

**Overall Assessment**: The implementation is correct and well-documented. However, there is one important issue regarding test practices that should be addressed.

## CRITICAL Issues

None identified.

## IMPORTANT Issues

### 1. Tests Use Blind Delays (Violates Project Standards)

**Files:**
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseEventBroadcasterTest.kt`

**Problem:** The tests use `Thread.sleep()` for synchronization in multiple places:

```kotlin
// Line 62
Thread.sleep(50)

// Line 87
Thread.sleep(50)

// Line 115
Thread.sleep(50)

// Line 158
Thread.sleep(100)
```

Per project standards (`/usr/local/workplace/mirror/thorg-root-mirror-2/ai_input/memory/deep/dont_use_blind_delays.md`):

> A **blind delay** is when we delay for some arbitrary duration, hoping an operation completes within that time. This is a hack. We never hack.

**Impact:** These delays may cause flaky tests and will slow down the test suite unnecessarily. The concurrent broadcast test sleeps 100ms which will add up over time.

**Suggested Fix:** Use reactive test utilities or proper await mechanisms:

```kotlin
// Option 1: Use StepVerifier from reactor-test
StepVerifier.create(flux.take(1))
    .then { broadcaster.broadcast(SseStreamId.ThorgMainWebview, event) }
    .expectNext(event)
    .verifyComplete()

// Option 2: Use CountDownLatch for synchronization
val receivedLatch = CountDownLatch(1)
val disposable = flux.subscribe {
    received.add(it.eventId.toString())
    receivedLatch.countDown()
}
broadcaster.broadcast(SseStreamId.ThorgMainWebview, event)
receivedLatch.await(1, TimeUnit.SECONDS)
```

### 2. Inconsistent Naming in Concurrent Test

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseEventBroadcasterTest.kt` (lines 126-166)

**Problem:** The test `"GIVEN concurrent broadcasts"` does not follow the GIVEN/WHEN/THEN structure used by other tests in the file. It goes directly to `it("THEN broadcasts complete without error")` without a `describe("WHEN ...")` wrapper.

**Suggested Fix:**
```kotlin
describe("GIVEN concurrent broadcasts from multiple threads") {
    describe("WHEN broadcasts occur simultaneously") {
        it("THEN broadcasts complete without error") {
            // ...
        }
    }
}
```

## Suggestions

### 1. Consider Using More Specific ValType

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventBroadcaster.kt` (line 51)

The warning log uses `ValType.STRING_USER_AGNOSTIC` for the emit result name:

```kotlin
out.warn("sse_emit_failed", Val(result.name, ValType.STRING_USER_AGNOSTIC))
```

Per project standards, ValType should be specific. Consider adding a dedicated `ValType.SSE_EMIT_RESULT` or similar if SSE emit failures will be tracked/analyzed. This is a minor suggestion - `STRING_USER_AGNOSTIC` is acceptable for operational metadata.

### 2. Document the Test Helper Function

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseEventBroadcasterTest.kt` (lines 170-181)

The `createTestEvent` helper could benefit from a brief KDoc explaining its purpose:

```kotlin
/** Creates a test [NoteInFocusSseEvent] with a fixed server start time for predictable test assertions. */
private fun createTestEvent(seqNum: Long, noteId: String, previousNoteId: String?): NoteInFocusSseEvent
```

## Documentation Updates Needed

None required. The acceptance criteria updates in the task document appropriately reflect completed work and deferred items.

## Verdict: REQUEST_CHANGES

The blind delays in tests violate a documented project standard and should be addressed before approval. The inconsistent test naming is a secondary concern but worth fixing for consistency.

**Priority of fixes:**
1. Replace `Thread.sleep()` with proper synchronization mechanisms
2. Fix test structure for concurrent broadcasts test
