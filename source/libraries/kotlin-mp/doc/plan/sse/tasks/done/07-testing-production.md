# Phase 7: Testing & Production

## Objective

Implement integration tests and verify production readiness.

## Related Decisions

- [d09-testing-framework](../../decisions_why/d09-testing-framework.md)

## Implementation Summary

### Tests Created

1. **SseHttpIntegTest.kt** - HTTP-level integration test
   - Verifies `Content-Type: text/event-stream` header
   - Uses `@MicronautTest` + JUnit5
   - Properly guarded with `isIntegTestEnabled()`

2. **SseFluxBuilderTest.kt** - Added heartbeat configuration test
   - Verifies `HEARTBEAT_INTERVAL` equals 15 seconds
   - Unit test approach (no 15+ second wait)

### Additional Changes

- Added `@SerdeImport` annotations in `SseFluxBuilder.kt` for KMP classes (`SseErrorEvent`, `NoteInFocusSseEvent`, `SseEventId`)
- Made `HEARTBEAT_INTERVAL` `internal` (was `private`) for testability

### Test Strategy

| Test Aspect | Approach | Location |
|-------------|----------|----------|
| Content-Type header | HTTP-level test | `SseHttpIntegTest` |
| Event structure (id, type, data) | Flux-level test | `SseFluxBuilderTest`, `ThorgMainWebviewSseControllerIntegTest` |
| Heartbeat configuration | Unit test | `SseFluxBuilderTest` |
| Error handling | Code review + existing tests | `SseFluxBuilderTest` |

## Production Checklist

### Implementation Checklist

- [x] Use Reactor Flux (not Kotlin Flow)
- [x] Add `produces = [MediaType.TEXT_EVENT_STREAM]` annotation
- [x] Return `Flux<Event<T>>` for proper SSE format
- [x] Validate input before returning Flux - N/A (no input parameters)
- [x] Use `@Serdeable` DTOs - `@SerdeImport` used for KMP shared classes
- [x] Capture request ID at controller entry
- [x] Add logging with Out/ValType
- [x] Handle errors in-band with error events
- [x] Add integration tests with @MicronautTest

### Long-Lived Connection Checklist

- [x] Add 15-second heartbeat comments (dual purpose: keepalive + stale detection)
- [x] Use `Sinks.directBestEffort()` for broadcasting
- [ ] Max 3 connections per endpoint with oldest-eviction - **NOT IN SCOPE for Phase 7**
- [x] Client-side stale stream detection (60s no-heartbeat threshold) - Implemented in TypeScript client (Phase 6)

### Infrastructure (localhost - minimal)

- [x] HTTP/1.1 sufficient for localhost-only server
- [x] No proxy/LB configuration needed
- [x] No authentication needed (127.0.0.1 binding)

## Resolved Questions

| Question | Answer |
|----------|--------|
| **Use cases** | Note in focus, markdown changes, cross-note health changes |
| **Authentication** | Not needed - localhost-only server (127.0.0.1) |
| **HTTP/2** | Not enabled, not needed for localhost single-client setup |

## Future Work

- **Event Replay**: `Last-Event-ID` replay deferred. See [../../follow-up/replay-addition.md](../../follow-up/replay-addition.md)
- **Max 3 connections**: Oldest-eviction connection limiting deferred

## Acceptance Criteria

- [x] Integration tests pass for all SSE endpoints
- [x] Content-type `text/event-stream` verified
- [x] Event structure verified (via Flux-level tests)
- [x] Error handling tested (pre-stream N/A, in-stream via existing tests)
- [x] Production checklist completed
