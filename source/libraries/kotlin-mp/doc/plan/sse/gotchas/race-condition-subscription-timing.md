# SSE Subscription Timing Race Condition

## Problem

Events emitted **before** a client's SSE subscription is fully active are **lost**.

The server uses `Sinks.many().multicast().directBestEffort()` which does not buffer events. If an event is broadcast while a client is still establishing its connection (HTTP headers received but Reactor Flux not yet subscribed), the event is silently dropped.

## Symptom

Tests or clients that:
1. Connect to SSE endpoint
2. Immediately trigger an action that emits an event
3. Wait for the event

...may timeout because the event was emitted before the subscription was ready.

## Solution

The server emits `SseConnectedEvent` immediately when a Flux subscription becomes active. Clients **must wait for this event** before triggering actions that produce SSE events.

```typescript
// Wait for subscription to be fully active
await waitForCondition(
  () => receivedEvents.some(e => e.eventType === 'connected'),
  { checkIntervalMs: 50, timeoutMs: 5000 }
);

// NOW safe to trigger actions
await triggerSomeAction();
```

## References

- `SseFluxBuilder.kt` - Emits connected event via `Flux.concat()`
- `SseConnectedEvent.kt` - The event class
- `ThorgSSEClient.eventDelivery.integtest.ts` - Example usage
