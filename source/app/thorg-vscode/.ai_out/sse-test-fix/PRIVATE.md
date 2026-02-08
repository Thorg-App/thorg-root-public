# SSE Test Fix - Implementation Notes

## Task Understanding

**Problem**: The integration test `ThorgSSEClient.eventDelivery.integtest.ts` times out because:
1. Test sets `connected = true` when HTTP response headers arrive
2. But Reactor Flux subscription may not be fully wired up yet
3. Server uses `Sinks.many().multicast().directBestEffort()` (non-buffering)
4. Events emitted before subscription is active are lost

**Goal**: Fix the race condition so the test can reliably wait for the Flux subscription to be ready before triggering events.

## Solution Implemented

**Server-side (Kotlin)**:
- Created `SseConnectedEvent` class implementing `SseEvent` with `eventType = "connected"`
- Modified `SseFluxBuilder.build()` to emit this event immediately when the Flux is subscribed
- Used `Flux.concat(connected, Flux.merge(events, heartbeat))` pattern to ensure connected event fires first
- Also fixed potential NPE bug with heartbeat code using `Event.of(null)` (Micronaut doesn't allow null data)

**Client-side (TypeScript)**:
- Updated `createSseEventCollector` to track `subscriptionReady` flag
- Flag becomes true when event with `eventType === "connected"` is received
- Test waits for `isSubscriptionReady()` instead of just `isConnected()` (HTTP headers)

## Files Modified

### Kotlin (Server)
1. `thorgCoreShared/.../sse/SseEventTypes.kt` - Added `CONNECTED` constant
2. `thorgCoreShared/.../sse/SseConnectedEvent.kt` - New event class
3. `thorgServer/.../sse/SseFluxBuilder.kt` - Emit SseConnectedEvent on subscription, fixed heartbeat
4. `thorgServer/test/.../sse/SseFluxBuilderTest.kt` - Updated test to expect connected event first

### TypeScript (Client)
1. `thorg-core-ts/.../ThorgSSEClient.eventDelivery.integtest.ts` - Wait for connected event, simplified parser

## Implementation Progress

- [x] Create plan
- [x] Create SseConnectedEvent class
- [x] Add CONNECTED constant to SseEventTypes
- [x] Modify SseFluxBuilder.kt to emit "connected" event
- [x] Update SseFluxBuilderTest to account for connected event
- [x] Update TypeScript test to wait for "connected" event
- [x] Verify existing Kotlin tests pass
- [x] Run compile.sh
- [x] Enable and verify integration test passes

## Key Decisions

1. **Used real event instead of SSE comment**: Originally planned to use SSE comment (`:connected`), but Micronaut's `Event.of(null)` throws NPE. Using a real `SseConnectedEvent` is cleaner and works with existing infrastructure.

2. **80/20 principle applied**: Simple solution - one new event class, minimal changes to existing code.

3. **No blind delays**: Test uses poll-await pattern with `waitForCondition()`.

---

## Code Review Notes (2026-01-20)

### Review Status: NEEDS_CHANGES

### Issues Found

1. **IMPORTANT - Heartbeat reuses SseConnectedEvent (SRP violation)**
   - Location: `SseFluxBuilder.kt` lines 76-85
   - The heartbeat code creates a `SseConnectedEvent` which is semantically wrong
   - Should either create a dedicated `SseHeartbeatEvent` or document why reuse is intentional
   - The comment says "no data payload" but Event is created WITH data

2. **IMPORTANT - console.error usage in test**
   - Location: `ThorgSSEClient.eventDelivery.integtest.ts` lines 197, 203
   - Violates CLAUDE.md guideline: "Do NOT use console.log, console.error"
   - Should use `Out` instance passed to the helper function

### Suggestions Made
- Extract SSE event creation to factory method (minor DRY improvement)
- Add explicit assertion messages for better test failure output
- Consider deduplicating KDoc between SseConnectedEvent and SseEventTypes.CONNECTED

### What Passed Review
- Race condition fix is correct (Flux.concat pattern)
- waitForCondition polling pattern follows deep memory guideline
- Proper annotations on new event class
- Good test structure with GIVEN/WHEN/THEN
- 80/20 principle applied well
