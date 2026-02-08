# Follow-Up: Last-Event-ID Replay Support

## Status: Deferred (Not in Initial Release)

## Context

This document describes how to add `Last-Event-ID` replay support to SSE. This was intentionally **deferred** from the initial SSE implementation per the 80/20 principle:

- Localhost single-client scenario makes drops rare
- Client can request full state via HTTP on reconnect (simpler recovery path)
- Can add buffer later without breaking changes

## When to Implement

Consider implementing if:
- Logs show frequent `sse_event_dropped` entries
- Users report stale state after reconnection
- Multi-client scenarios emerge

---

## Implementation Plan

### 1. Server-Side: Last-Event-ID Header Support

```kotlin
@Get("/events", produces = [MediaType.TEXT_EVENT_STREAM])
fun stream(
    request: HttpRequest<*>,
    @Header("Last-Event-ID") lastEventId: String?
): Flux<Event<MyDto>> {
    val startFrom = lastEventId?.toLongOrNull() ?: 0L

    // Replay buffered events since lastEventId
    val buffered = eventService.getEventsSince(startFrom)
    val live = eventService.getLiveStream()

    return Flux.concat(buffered, live)
        .map { Event.of(it).id(it.id.toString()) }
}
```

### 2. Event Buffer Implementation

```kotlin
@Singleton
class EventBuffer {
    private val buffer = ConcurrentLinkedDeque<BufferedEvent>()
    private val maxSize = 1000  // Keep last 1000 events

    fun add(event: BufferedEvent) {
        buffer.addLast(event)
        while (buffer.size > maxSize) {
            buffer.removeFirst()
        }
    }

    fun getEventsSince(eventId: Long): Flux<BufferedEvent> {
        return Flux.fromIterable(buffer)
            .filter { it.id > eventId }
    }
}
```

### 3. Event Service Integration

Events go to BOTH sink AND buffer:

```kotlin
fun publish(event: SseEvent) {
    eventBuffer.add(event)           // For replay
    sink.tryEmitNext(event)          // For live delivery
}
```

### 4. Configuration

```kotlin
@ConfigurationProperties("thorg.sse")
data class SseConfig(
    val bufferSize: Int = 100,  // Start conservative
    val heartbeatIntervalSeconds: Int = 15
)
```

### 5. Buffer Size Tuning

**How buffer size fits in:**
```
Client connects → Server streams events with IDs
         ↓
  Client disconnects (network blip, VSCode reload)
         ↓
  Events continue → stored in bounded buffer (100 events)
         ↓
  Client reconnects with Last-Event-ID: 42
         ↓
  Server replays events 43-N from buffer, then continues live stream
```

**Tuning guidance:**
- Start with 100 events
- Monitor: If clients frequently miss events on reconnect, increase
- For thorg's use cases (note focus, markdown changes), 100 should be sufficient

---

## Implementation Checklist

- [ ] Add `EventBuffer` singleton with configurable max size
- [ ] Update `EventService.publish()` to store events in buffer
- [ ] Add `@Header("Last-Event-ID")` parameter to SSE controller endpoints
- [ ] Implement `getEventsSince()` to replay buffered events
- [ ] Add integration tests for reconnection with `Last-Event-ID`
- [ ] Update client-side to verify `Last-Event-ID` is sent on reconnect (EventSource does this automatically)

---

## Decision Record

**Decision**: Defer buffer implementation for initial release.

**Rationale**:
- Aligns with 80/20 principle (KISS for initial impl)
- Localhost single-client scenario makes drops rare
- If logs show reconnection issues in practice, buffer can be added
- Keeps initial implementation focused and simpler

**Recovery path without buffer**: Client requests full state via HTTP on reconnect.
