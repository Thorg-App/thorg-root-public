# SSE Implementation Review

## Verdict: READY

Overall, this is a well-designed and thoroughly tested SSE (Server-Sent Events) implementation. The architecture is clean, thread-safety is properly handled, and the code follows established patterns in the codebase.

---

## Summary

This PR implements SSE (Server-Sent Events) support for real-time event streaming from thorg-server to clients (webview and extension host). Key components:

**Kotlin/Server Side:**
- `SseEvent` sealed interface hierarchy in `thorgCoreShared` (shared KMP module)
- `SseEventBroadcaster` - thread-safe multicast sink management using Reactor
- `SseFluxBuilder` - builds SSE streams with heartbeats, error handling, and lifecycle logging
- `SseEventIdFactory` - generates unique event IDs with server-restart detection
- `SseInternalEventBridge` - bridges kernel events to SSE events
- Two SSE controllers: `ThorgMainWebviewSseController` and `ThorgExtHostSseController`

**TypeScript/Client Side:**
- `ThorgSSEClient` interface and `ThorgSSEClientImpl` implementation
- `sseEventWiring.ts` - handles EventSource connection and type-safe event dispatch
- React context `ThorgSSEClientContext` for webview integration
- Integration test using EventSource polyfill for Node.js

---

## Logical Issues Found

### None Critical

The implementation is solid. No bugs, security issues, or architectural violations were found.

---

## Analysis Notes

### Thread Safety - GOOD
- `SseEventBroadcasterImpl` uses `ConcurrentHashMap.computeIfAbsent` correctly for lazy sink initialization
- `SseEventIdFactory` uses `AtomicLong` with `computeIfAbsent` for thread-safe ID generation
- Both patterns are appropriate and well-tested

### Error Handling - GOOD
- `SseFluxBuilder.onErrorResume` sends `SseErrorEvent` to client before completing stream
- Error logging uses structured logging with `Val` types as required
- Connection lifecycle events (complete/cancel/error) are properly logged

### Race Condition Mitigation - GOOD
- `SseConnectedEvent` is emitted immediately on Flux subscription to signal readiness
- Client waits for `onConnected` callback before triggering actions
- This solves the documented race condition (HTTP headers arrive before Reactor subscription active)

### Resource Management - GOOD
- SSE connections are properly cleaned up on cancel/complete
- `SseInternalEventBridge` has `@PreDestroy` cleanup for event listener
- TypeScript side exposes `close()` on `SseConnection`

### Duplication Analysis - ACCEPTABLE
Two controller classes (`ThorgMainWebviewSseController` and `ThorgExtHostSseController`) are nearly identical. However:
- They have different `STREAM_ID` constants
- Comments indicate they "may diverge in future"
- The controllers are minimal (~50 lines each) - the logic is properly extracted to `SseFluxBuilder`
- Premature abstraction would add complexity without clear benefit

### TypeScript Event Types - ACCEPTABLE
`SseEventTypeValues` in TypeScript duplicates values from Kotlin's `SseEventTypes`:
```typescript
export const SseEventTypeValues = {
  NOTE_IN_FOCUS: 'noteInFocus',
  ERROR: 'error',
} as const;
```
This is documented with "UPDATE THIS when adding new SSE event types" and is necessary because Kotlin/JS exports string constants without literal types. The trade-off is acceptable given TypeScript's type system limitations with external JS.

### `runBlocking` Usage - ACCEPTABLE
Used in several places:
- Controller logging (before returning Flux)
- `SseFluxBuilder` lifecycle callbacks (doOnComplete, doOnCancel, doOnError)
- `SseInternalEventBridge` @PostConstruct/@PreDestroy
- `SseEventBroadcasterImpl.broadcast`

These are all acceptable contexts per the codebase patterns - they're either:
- On non-critical paths (lifecycle logging)
- In lifecycle hooks where blocking is expected
- Necessary for bridging to suspend Out.info/warn/error calls

### Sink Type Choice - GOOD
`Sinks.many().multicast().directBestEffort()` is correctly chosen:
- `directBestEffort` drops events on slow subscribers rather than buffering
- Comment references design decision doc (d05)
- `FAIL_ZERO_SUBSCRIBER` is correctly ignored (expected during startup)
- Appropriate for localhost single-client scenario

---

## Minor Observations (Not Blocking)

1. **Test Helper Duplication**: `createTestEvent()` helper function is duplicated in `SseEventBroadcasterTest.kt` and `SseFluxBuilderTest.kt`. Could extract to shared test utility, but not critical.

2. **Console Logging in TypeScript**: The SSE client uses `console.log/warn/error` directly. This is acceptable in browser context where structured logging isn't available, and matches the pattern used elsewhere in the webview code.

3. **Missing HEARTBEAT handler**: TypeScript `SseEventHandlers` only includes `NOTE_IN_FOCUS`, not `HEARTBEAT`. This is correct - heartbeats are ignored client-side, but the type omission is intentional to avoid unnecessary handler boilerplate.

---

## Documentation Updates Needed

None required. The implementation includes:
- Comprehensive KDoc/TSDoc on interfaces
- Design decision references (d05-best-effort-delivery.md)
- Gotcha documentation (race-condition-subscription-timing.md, sse-named-events-require-addEventListener.md)

---

## Conclusion

This is a clean, well-architected SSE implementation that:
- Follows established patterns in the codebase
- Handles thread safety correctly
- Has comprehensive test coverage
- Documents edge cases and gotchas

**Approved for merge.**
