# SSE Plan Review: Gaps & Open Questions

**Document Reviewed**: `doc/sse-plan.md`
**Date**: 2026-01-17

## Summary

The SSE plan is well-structured with clear rationale for key decisions (Reactor Flux over Kotlin Flow, one endpoint per view, two-phase error handling). However, several areas need clarification before implementation.

---

## 1. Open Questions (Blocking)

### 1.1 Event DTO Design ✅ RESOLVED

**Resolution**: Added "SSE Event Type Design" section to the plan covering:

- `SseEvent` sealed interface in `thorgCoreShared` with base fields (`eventId`, `timestampMillis`, `eventType`)
- `SseEventTypes` object for discriminator constants (shared between Kotlin and TypeScript)
- `NoteInFocusSseEvent` as initial concrete type
- Kotlin/JS `@OmniExport` generates TypeScript types automatically
- TypeScript handler map pattern with type-safe dispatch
- Separation between wiring module (generic) and feature handlers (specific)

### 1.2 Event ID Generation ✅ RESOLVED

**Resolution**: Added "Event ID Design" section with structured `SseEventId`:

- `serverStartTimeMillis` - ensures uniqueness across server restarts
- `streamName` - per-stream monotonic ordering without cross-stream clashes
- `sequenceNum` - atomic Long counter per stream

Serialization: JSON object (not flattened string). `toString()` for human-readable logs/debugging.
`SseEventIdFactory` singleton manages per-stream counters.

### 1.3 Integration Points with Existing Code ✅ RESOLVED

**Resolution**: Added "Integration with EventSystem" section:

- SSE is a delivery mechanism, agnostic to event origin
- Events flow through existing `EventSystem` (no modification needed)
- Per-view SSE listeners register with EventSystem for specific `EventType`s
- Listeners convert internal events to `SseEvent` and emit to Reactor Sink
- Event origins: VSCode (note focus, single doc edits) and Server (cross-doc refactoring, health checks)

---

## 2. Architectural Questions

### 2.1 Multiple Connections to Same Endpoint ✅ RESOLVED

**Resolution**: Added "Connection Management" section to the plan covering:

- **Max connections**: 3 per endpoint (1 expected, 3 as safety margin)
- **Eviction policy**: Oldest connection closed when limit exceeded (handles VSCode reload gracefully)
- **Stale connection cleanup**: Heartbeat-based detection (industry standard approach)
  - Server-side: Failed heartbeat write triggers connection cleanup via `doOnError`
  - Client-side: Should monitor for missing heartbeats (stale stream detection)
- **Heartbeat dual purpose**: Keeps proxies alive AND detects dead connections

**Research confirms** heartbeat-based stale detection is the recommended SSE pattern:
- SSE comment heartbeats (`: keepalive\n\n`) are ignored by EventSource but reset idle timers
- Writing to a dead TCP socket throws, Reactor catches it, connection removed from subscribers
- Industry standard interval: 15-30 seconds (plan uses 15s)

### 2.2 Event Ordering Across Sources

**Question**: If events come from different sources (note focus from editor, health from analyzer), are they guaranteed to be ordered causally?

Example scenario:
1. User focuses note A (event 1)
2. Health analyzer detects broken link in note A (event 2)

Must event 2 always arrive after event 1?

### 2.3 Critical Event Delivery

**Concern**: `directBestEffort()` drops events for slow consumers.

For most events this is fine, but:
- What if a health status change is dropped?
- Should critical events use a different strategy (buffer)?

**Suggestion**: Consider categorizing events as "best-effort" vs "reliable" if this becomes an issue.

---

## 3. Implementation Gaps

### 3.1 Testing Alignment

**Issue**: Document shows JUnit5/`@MicronautTest`, but CLAUDE.md states:
> Use Kotest DescribeSpec with GIVEN/WHEN/THEN pattern

**Question**: Should SSE tests follow existing Kotest patterns? If mixing is OK, document why.

### 3.2 Graceful Shutdown

**Gap**: Not addressed:
- What happens to active SSE connections when server restarts?
- Should clients receive a "server shutting down" event?
- How long to wait for graceful termination?

### 3.3 TypeScript Client Integration

**Gap**: The TypeScript client example is standalone. Not addressed:
- Integration with existing VSCode extension structure
- State management for SSE data in React components
- Reconnection backoff strategy (exponential?)

---

## 4. Security Considerations

### 4.1 DNS Rebinding

**Question**: Even though server binds to 127.0.0.1, DNS rebinding attacks could still be possible. Should there be:
- Origin header validation?
- CORS configuration restricting to `vscode-webview://`?

### 4.2 Rate Limiting

**Gap**: No mention of:
- Max event rate per second
- Protection against event flooding from misbehaving internal components

---

## 5. Operational Concerns

### 5.1 Buffer Overflow Notification

**Gap**: If client is offline longer than buffer capacity (100 events), it misses events permanently. Options:
1. Accept gaps (current implicit approach)
2. Send "gap detected, please refresh" event
3. Increase buffer size

**Question**: Which approach is preferred?

### 5.2 Migration Strategy

**Gap**: Not addressed:
- Is there existing polling-based functionality being replaced?
- Rollout strategy (feature flag?)
- Rollback plan if issues discovered?

### 5.3 Monitoring & Observability

**Gap**: No mention of:
- Metrics to track (connection count, event throughput, dropped events)
- Health check endpoint for SSE subsystem
- Alerting thresholds

---

## 6. Minor Clarifications Needed

| Item | Question |
|------|----------|
| **Heartbeat interleaving** | `Flux.merge` doesn't guarantee ordering. Is it OK if heartbeat arrives between related data events? |
| **Event filtering** | Can clients filter server-side, or must all filtering be client-side? |
| **Memory footprint** | What's expected memory per SSE connection? Any sizing guidance? |
| **Retry jitter** | Should TypeScript client use jitter to avoid thundering herd on mass reconnect? |

---

## 7. Recommendations

1. **Before implementation**: Define concrete DTO classes for each event type with fields documented
2. **Add to plan**: Event ID generation strategy section
3. **Add to plan**: Integration diagram showing event flow from source to SSE endpoint
4. **Clarify**: Testing approach - Kotest vs JUnit5 for SSE tests
5. **Consider adding**: Graceful shutdown section with termination event

---

## 8. Strengths of Current Plan

To be clear, the plan does many things well:
- Clear rationale for Reactor Flux decision with linked GitHub issues
- One endpoint per view is clean, SRP-compliant design
- Two-phase error handling is well thought out
- Production checklist is comprehensive
- References are valuable

The gaps identified above are clarifications to ensure smooth implementation, not fundamental flaws.
