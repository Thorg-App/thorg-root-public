# SSE Implementation Plan Review

## Summary

- **Reactor Flux choice is correct**: Kotlin Flow + Micronaut SSE has [unfixed bugs (Issue #11138)](https://github.com/micronaut-projects/micronaut-core/issues/11138) that cause connection closure after first emit - using Reactor Flux is the right workaround.
- **Architecture is sound**: One endpoint per view pattern follows SRP, is self-documenting, and aligns with existing controller patterns in the codebase.
- **Best-effort delivery appropriate**: For localhost single-client scenario with VSCode extension, `directBestEffort()` is the right choice - avoids memory issues while drops should be rare.
- **Minor gap identified**: The plan mentions both "100 event buffer for Last-Event-ID replay" AND "directBestEffort (no buffering)" - these need clarification as they represent different strategies.
- **Integration points validated**: Existing EventSystem, AdminController shutdown, CORS config, and test patterns are compatible with the plan.

---

## Research Questions Addressed

1. Is Reactor Flux the right choice given Micronaut + Kotlin context?
2. Is the "one endpoint per view" pattern appropriate?
3. Is the ClientDestEvent routing mechanism sound?
4. Is best-effort delivery correct for this use case?
5. Are there missing considerations for production readiness?
6. Are there better patterns for SSE in Micronaut/Kotlin?
7. Should WebSocket be considered?

---

## Findings

### 1. Architecture Validation

#### Reactor Flux: Correct Choice

The plan correctly identifies Kotlin Flow issues. Research confirms:

- **[Issue #11138](https://github.com/micronaut-projects/micronaut-core/issues/11138)**: SSE connection closes on first emitted value. Status: **OPEN as of May 2025** with no fix version mentioned.
- **[Issue #8768](https://github.com/micronaut-projects/micronaut-core/issues/8768)**: SafeFlow serialization errors with Micronaut Serialization.

Reactor Flux is the [recommended approach in Micronaut documentation](https://micronaut-projects.github.io/micronaut-reactor/latest/guide/) and works reliably with SSE.

**Verdict**: Reactor Flux is the correct choice until Kotlin Flow issues are resolved.

#### One Endpoint Per View: Appropriate

This pattern aligns well with:
- **Existing codebase patterns**: Controllers in `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/` follow single-responsibility design.
- **SRP principle**: Each controller documents what events that view receives.
- **Extensibility**: Adding new views means adding new controllers, not modifying existing ones.

**Verdict**: Sound design choice.

#### ClientDestEvent Routing: Sound with Minor Observation

The routing mechanism where events carry `clientDestinationStreams: Set<SseStreamId>` is reasonable:
- Leverages existing `EventSystem` infrastructure
- Compile-time safety with enum-based stream IDs
- Prevents echo-back to source client

**Observation**: This introduces a dependency between internal event types and SSE concerns. Consider whether a separate "SSE Router" component might be cleaner than embedding routing info in events themselves.

**Verdict**: Acceptable for initial implementation; can refactor later if needed.

#### Best-Effort Delivery: Correct

For localhost single-client:
- Drops should be extremely rare (single consumer, local network)
- `directBestEffort()` [avoids memory leaks](https://github.com/reactor/reactor-core/issues/3028) that buffering strategies can cause
- Recovery path (client requests full state via HTTP) is appropriate

**Verdict**: Correct choice.

---

### 2. Gaps and Risks

#### Gap 1: Buffer vs Best-Effort Tension (Medium Priority)

The plan mentions BOTH:
1. "Use `Sinks.many().multicast().directBestEffort()` for all events" (Section D2)
2. "Event Buffer Implementation" with 1000 event buffer for `Last-Event-ID` replay (Section 7.2)

**Tension**: `directBestEffort()` does NOT buffer. If we want Last-Event-ID replay support, we need a separate buffer mechanism (like the `EventBuffer` class shown), OR we use `onBackpressureBuffer()` instead.

**Recommendation**: Clarify whether Last-Event-ID replay is a required feature. If yes, the buffer is SEPARATE from the Sink and requires additional implementation. If no, remove Section 7.2.

#### Gap 2: thorgCoreShared Package Structure (Low Priority)

The plan places SSE event types in `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/`. Currently, `thorgCoreShared/src/commonMain/kotlin/com/` only contains `asgard/` directory (`.gitkeep`). The `thorg/` namespace needs to be created.

**Recommendation**: This is straightforward - just create the directory structure during implementation.

#### Gap 3: runBlocking in Flux Callbacks (Low Priority)

The plan acknowledges using `runBlocking` to bridge Flux operators and coroutine context for logging. This is a common pattern but can cause thread starvation if overused.

**Recommendation**: Accept for logging purposes; document as known limitation. Consider structured logging that doesn't require coroutine context.

#### Gap 4: Connection Limits at Framework Level (Low Priority)

The plan implements app-level connection limits (3 per endpoint). It doesn't discuss Micronaut/Netty-level connection limits.

**Recommendation**: For localhost single-client, app-level limits are sufficient. Default Netty settings are fine.

#### Gap 5: Test Timeout Handling (Medium Priority)

SSE tests need timeout protection to prevent hangs. The plan mentions `withTimeout` but doesn't show patterns for:
- Waiting for specific number of events
- Testing heartbeat timing
- Testing reconnection with Last-Event-ID

**Recommendation**: Create test utilities for SSE, similar to how `ThorgKernelForTests` provides test conveniences.

---

### 3. Alternative Approaches

#### SSE vs WebSocket Comparison

| Aspect | SSE | WebSocket | For thorg |
|--------|-----|-----------|-----------|
| Direction | Server to Client | Bidirectional | SSE sufficient - no client-to-server streaming needed |
| Reconnection | [Auto-reconnect built-in](https://ably.com/blog/websockets-vs-sse) | Manual implementation | SSE advantage |
| Complexity | Standard HTTP | Protocol upgrade, separate server | SSE simpler |
| Last-Event-ID | Built-in header | Not built-in | SSE advantage for recovery |
| Binary data | Text only | Binary + Text | Not needed for thorg events |

**Verdict**: SSE is the correct choice. WebSocket would add complexity without benefits for this use case.

#### Reactor Sinks Configuration Options

| Configuration | Behavior | Memory Risk | Use Case |
|---------------|----------|-------------|----------|
| `unicast()` | Single subscriber | Low | Not applicable (multiple views) |
| `multicast().directBestEffort()` | Skip slow subscribers, no buffer | **Low** | **Recommended** |
| `multicast().directAllOrNothing()` | Drop for ALL if any slow | Low | Not recommended |
| `multicast().onBackpressureBuffer()` | Buffer for slow subscribers | **High** (potential OOM) | Only if buffering required |
| `replay()` | New subscribers get history | Configurable | For Last-Event-ID replay |

**Recommendation**: Use `directBestEffort()` as primary strategy. If Last-Event-ID replay is required, implement a separate bounded buffer (as shown in plan Section 7.2) rather than switching Sink strategy.

---

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **Reactor Flux + directBestEffort** (plan choice) | Use Reactor Flux with best-effort delivery, separate event buffer for replay | No memory issues; drops logged; works with Micronaut SSE | Kotlin Flow would be more idiomatic; requires Reactor dependency | Medium | Current thorg use case |
| **Kotlin Flow (if fixed)** | Use native Kotlin Flow with Micronaut | More idiomatic Kotlin; no extra dependency | Blocked by [Issue #11138](https://github.com/micronaut-projects/micronaut-core/issues/11138) (still open) | Low (if it worked) | Future consideration when bugs fixed |
| **WebSocket** | Replace SSE with WebSocket | Bidirectional; binary support | More complex; no auto-reconnect; overkill for server-to-client push | High | If bidirectional communication needed |
| **Reactor with onBackpressureBuffer** | Buffer events for slow subscribers | Handles backpressure; simpler Last-Event-ID | [Memory leak risk](https://github.com/reactor/reactor-core/issues/3028) if buffer unbounded | Medium | High-reliability requirements where drops unacceptable |
| **Polling (fallback)** | Client polls /events endpoint periodically | Simplest; no streaming complexity | High latency; inefficient; not real-time | Low | Fallback if SSE fails |

**Recommended**: The plan's choice (Reactor Flux + directBestEffort) is correct.

---

## Questions Requiring Human Input

### Q1: Last-Event-ID Replay Priority (Blocking)

**Context**: The plan describes both `directBestEffort()` (no buffering) and an event buffer for Last-Event-ID replay. These serve different purposes.

**Question**: Is Last-Event-ID replay a required feature for the initial implementation?

**Options**:
- **A. Yes, required**: Implement separate EventBuffer class as shown in Section 7.2. Events go to both sink AND buffer.
- **B. No, defer**: Use directBestEffort only. Client can request full state via HTTP on reconnect. Add buffer later if needed.
- **C. Partial**: Only buffer for specific event types (e.g., note focus) not all.

**Recommendation**: Option B (defer) aligns with 80/20 principle. Add buffer when/if logs show reconnection issues.

### Q2: Initial View Set

**Context**: Plan defines 4 stream IDs: ThorgMainView, VSCThorgMain, Preview, HealthPanel.

**Question**: Which views need SSE in the initial implementation?

**Options**:
- **A. All 4**: Implement all endpoints from the start
- **B. Start with 1-2**: Implement most critical (e.g., just ThorgMainView), add others incrementally
- **C. User's choice**: Let user specify which to implement first

**Recommendation**: Start with the view that has the clearest immediate use case.

### Q3: Event ID Wire Format

**Context**: The plan exposes `serverStartTimeMillis` in the event ID JSON format. This is internal implementation detail.

**Question**: Is exposing server start time acceptable, or should it be obfuscated?

**Options**:
- **A. Expose**: Useful for debugging, not a security risk for localhost-only
- **B. Obfuscate**: Hash or encode to hide internal timing
- **C. Simplify**: Use simpler format like `{stream}:{seq}` without timestamp

**Recommendation**: Option A is fine for localhost-only server.

### Q4: Metrics Beyond Logging

**Context**: Plan logs dropped events and connection lifecycle. Doesn't mention metrics export.

**Question**: Are observability metrics needed beyond structured logging?

**Options**:
- **A. Logging sufficient**: Start with structured logging, add metrics if needed
- **B. Add Micrometer**: Export SSE metrics (connections, events, drops) to Micrometer
- **C. Custom counters**: Add simple atomic counters exposed via admin endpoint

**Recommendation**: Option A - start simple, add metrics if monitoring needs arise.

---

## Recommendations

1. **Proceed with Reactor Flux**: The plan's choice is validated by the still-open Kotlin Flow bugs.

2. **Clarify buffer vs best-effort**: Resolve the tension in Section D2 vs Section 7.2 before implementation begins. Recommend deferring replay buffer to simplify initial implementation.

3. **Create thorg namespace in thorgCoreShared**: Minor prep work needed to create `com.thorg.core.shared.sse` package.

4. **Start with one endpoint**: Consider implementing just the most critical SSE endpoint first (likely ThorgMainView) as a proof of concept before adding all views.

5. **Add SSE test utilities**: Create helpers for testing SSE streams with proper timeout handling and event collection.

6. **Document runBlocking usage**: Add comment explaining why runBlocking is used in Flux callbacks for logging, as it's a code smell that has justification.

---

## Sources

- [Micronaut SSE and Kotlin Flow Issue #11138](https://github.com/micronaut-projects/micronaut-core/issues/11138)
- [Micronaut Serialization + Kotlin Flow + SSE Issue #8768](https://github.com/micronaut-projects/micronaut-core/issues/8768)
- [Micronaut Reactor Guide](https://micronaut-projects.github.io/micronaut-reactor/latest/guide/)
- [Micronaut SSE Documentation](https://github.com/micronaut-projects/micronaut-core/blob/4.9.x/src/main/docs/guide/httpServer/sse.adoc)
- [Reactor Sinks Reference](https://projectreactor.io/docs/core/release/reference/coreFeatures/sinks.html)
- [Reactor Sinks Memory Leak Issue #3028](https://github.com/reactor/reactor-core/issues/3028)
- [WebSockets vs SSE Comparison (Ably)](https://ably.com/blog/websockets-vs-sse)
- [SSE vs WebSockets (SoftwareMill)](https://softwaremill.com/sse-vs-websockets-comparing-real-time-communication-protocols/)
