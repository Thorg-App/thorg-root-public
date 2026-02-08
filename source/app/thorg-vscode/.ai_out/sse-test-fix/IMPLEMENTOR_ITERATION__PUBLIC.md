# Implementation Review Fixes - Iteration

## Summary

Addressed 2 issues identified in the implementation review.

## Changes Made

### Issue 1: Heartbeat reuses SseConnectedEvent (SRP Violation) - FIXED

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseFluxBuilder.kt`

**Solution**: Reverted heartbeat to the original simple implementation from git history.

**Before** (incorrect - reusing SseConnectedEvent):
```kotlin
val heartbeat: Flux<Event<SseEvent>> = Flux.interval(HEARTBEAT_INTERVAL)
    .map {
        val heartbeatEvent = SseConnectedEvent(
            eventId = eventIdFactory.nextId(streamId),
            timestampMillis = System.currentTimeMillis(),
        )
        Event.of<SseEvent>(heartbeatEvent).comment("keepalive")
    }
```

**After** (correct - null data with comment only):
```kotlin
// Heartbeats use SSE comment-only format (no data payload) to keep connections alive.
val heartbeat: Flux<Event<SseEvent>> = Flux.interval(HEARTBEAT_INTERVAL)
    .map { Event.of<SseEvent>(null).comment("keepalive") }
```

This restores the original pattern where heartbeats are just SSE comments with no data payload, avoiding the semantic confusion of reusing `SseConnectedEvent` for a different purpose.

### Issue 2: Test uses console.error (Logging Guideline Violation) - FIXED

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.integtest.ts`

**Solution**:
1. Added `Out` and `ValError` imports from `thorg-core-shared-ts`
2. Updated `createSseEventCollector` function signature to accept `out: Out` parameter
3. Replaced `console.error` with `out.errorNoWaiting()` and wrapped errors in `ValError`

**Before**:
```typescript
console.error('[TEST] SSE response error:', err);
console.error('[TEST] SSE request error:', err);
```

**After**:
```typescript
out.errorNoWaiting('sse_response_error_in_test', new ValError(err));
out.errorNoWaiting('sse_request_error_in_test', new ValError(err));
```

## Verification

- Kotlin server builds successfully (`./copy_thorg_server_to_vsc.sh`)
- TypeScript compiles successfully (`./compile.sh`)
- All 853 core TypeScript tests pass (`npm run test:core`)
- All Kotlin SSE tests pass (`./gradlew :kotlin-jvm:thorgServer:test --tests 'com.thorg.server.sse.*'`)

## Files Modified

| File | Change |
|------|--------|
| `SseFluxBuilder.kt` | Reverted heartbeat to original null-data pattern |
| `ThorgSSEClient.eventDelivery.integtest.ts` | Added `Out`, `ValError` imports; pass `out` to helper function; use proper logging |
