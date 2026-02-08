# SSE Integration Test Fix

## Summary

Fixed the race condition in `ThorgSSEClient.eventDelivery.integtest.ts` that caused test timeouts. The root cause was that the test's "connected" state was set when HTTP headers arrived, but the Reactor Flux subscription wasn't fully wired up yet, causing early events to be lost.

## Solution

Introduced `SseConnectedEvent` - a new SSE event type that the server emits immediately when a Flux subscription becomes active. This allows clients to reliably detect when the SSE stream is ready to receive events.

## Changes

### Server (Kotlin)

| File | Change |
|------|--------|
| `SseEventTypes.kt` | Added `CONNECTED = "connected"` constant |
| `SseConnectedEvent.kt` | New event class implementing `SseEvent` |
| `SseFluxBuilder.kt` | Emits `SseConnectedEvent` first when Flux is subscribed |
| `SseFluxBuilderTest.kt` | Updated to expect connected event as first event |

### Client (TypeScript)

| File | Change |
|------|--------|
| `ThorgSSEClient.eventDelivery.integtest.ts` | Wait for "connected" event before triggering test events |

## Test Results

- All 853 TypeScript tests pass
- All Kotlin SSE tests pass
- Previously-skipped integration test now works reliably

## Architecture

```
Client connects to SSE endpoint
    |
    v
Server receives HTTP request
    |
    v
Flux subscription starts
    |
    v
SseConnectedEvent emitted <-- NEW: Signals subscription is ready
    |
    v
Client receives "connected" event
    |
    v
Client sets isSubscriptionReady = true
    |
    v
Test proceeds to trigger events (no race condition)
```
