# RESEARCH Private Notes: SSE Plan Review

## Information Gathered

### Codebase Exploration
- **EventSystem**: Interface at `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventSystem.kt`
  - Extends EventEmitter
  - Has listener registration pattern
  - Already has sequence numbers on events (EventSequenceNum)

- **Event sealed class**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/Event.kt`
  - Uses atomicfu counter for sequence numbers
  - Already serializable

- **AdminController.shutdownServer**: Existing shutdown pattern with daemon thread, 100ms delay
  - Good integration point for SSE shutdown notification

- **No existing Reactor/Flux usage** in codebase - this is a new dependency

- **No existing SSE endpoints** - greenfield implementation

- **@OmniExport usage**: Confirmed pattern in asgardCoreShared and thorgCoreShared jsMain

- **CORS config**: Already configured in application.yml for vscode-webview and 127.0.0.1:8000

- **Test patterns**: @MicronautTest with JUnit5, not Kotest for server tests

### Web Research Findings

1. **Kotlin Flow + Micronaut SSE Issue #11138**: STILL OPEN as of May 2025
   - Connection closes after first value
   - No fix version mentioned
   - Plan's choice of Reactor Flux is VALIDATED

2. **Reactor Sinks.directBestEffort**:
   - Safer for memory than onBackpressureBuffer
   - Drops for slow subscribers rather than buffering
   - Known memory leak fix in 3.4.17

3. **SSE vs WebSocket for localhost single client**:
   - SSE is simpler, auto-reconnect built-in
   - HTTP/1.1 sufficient for localhost
   - No bidirectional needs in plan use cases

## Key Validation Points

1. **Reactor Flux choice**: CORRECT - Kotlin Flow has unfixed bugs
2. **One endpoint per view**: SOUND - SRP, self-documenting
3. **directBestEffort()**: CORRECT - avoids memory issues
4. **Best-effort delivery**: APPROPRIATE for single-client localhost
5. **ClientDestEvent routing**: REASONABLE design

## Concerns/Gaps Found

1. **Event Buffer vs directBestEffort tension**: Plan mentions both "100 event buffer" AND directBestEffort(). These are somewhat contradictory - need clarification.

2. **thorgCoreShared SSE types location**: Plan says put SSE event types in thorgCoreShared/src/commonMain but current structure only has asgard packages there. Need to create thorg/core/shared/sse package.

3. **SseEvent vs Event naming**: Plan introduces SseEvent as separate from existing Event. This is correct for separation of concerns but worth noting.

4. **No consideration of SSE connection pooling/limits at Micronaut level** - only app-level limits discussed.

5. **runBlocking usage in Flux callbacks**: Plan correctly notes this but it's a code smell. Consider alternatives.

6. **Missing: How to test SSE streams with timeout protection** - tests need careful timeout handling.

7. **Last-Event-ID replay**: Buffer implementation needs thought about what happens if buffer fills before client reconnects.

## Questions for Human Input

1. Buffer size + directBestEffort: Which takes precedence? Are we doing replay OR best-effort?
2. Event ID format: Should serverStartTimeMillis really be exposed in wire format?
3. Priority of views: Are all 3 views (main, preview, health) needed initially?
4. Do we need SSE metrics beyond logging (Prometheus/StatsD)?
