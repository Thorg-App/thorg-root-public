# Phase 4: Event Broadcasting & Connection Management

## Objective

Implement event broadcasting via Reactor Sinks and connection lifecycle management.

## Related Decisions

- [d04-event-routing-strategy](../../decisions_why/d04-event-routing-strategy.md)
- [d05-best-effort-delivery](../../decisions_why/d05-best-effort-delivery.md)

## Tasks

### 4.1 SSE Listener Pattern

```kotlin
@Singleton
class ThorgMainWebviewSseListener(
    private val eventSystem: EventSystem,
    private val sseEventIdFactory: SseEventIdFactory,
) {
    private val myStreamId = SseStreamId.ThorgMainWebview

    private val sink: Sinks.Many<SseEvent> = Sinks.many()
        .multicast()
        .directBestEffort()

    @PostConstruct
    fun register() {
        eventSystem.registerListener(EventType.FocusedNoteChanged) { event ->
            val focusEvent = event as FocusedNoteChangedEvent
            val sseEvent = focusEvent.toSseEvent(sseEventIdFactory.nextId(myStreamId.name))
            sink.tryEmitNext(sseEvent)
        }
        // Add more event type registrations as needed
    }

    fun stream(): Flux<SseEvent> = sink.asFlux()
}
```

### 4.2 Event Conversion

```kotlin
// Extension function to convert existing internal event to SSE wire format
fun FocusedNoteChangedEvent.toSseEvent(eventId: SseEventId): SseEvent =
    NoteInFocusSseEvent(
        eventId = eventId,
        timestampMillis = System.currentTimeMillis(),
        noteId = this.newNoteId.value,
        previousNoteId = this.previousNoteId?.value,
    )
```

### 4.3 Event Service for Broadcasting

```kotlin
@Singleton
class EventService(
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(EventService::class)

    private val sink: Sinks.Many<UserEvent> = Sinks.many()
        .multicast()
        .directBestEffort()

    fun publish(event: UserEvent) {
        val result = sink.tryEmitNext(event)

        if (result.isFailure) {
            runBlocking {
                out.error(
                    "sse_event_dropped",
                    Val(event.eventType, ValType.STRING_USER_AGNOSTIC),
                    Val(result.name, ValType.STRING_USER_AGNOSTIC)
                )
            }
        }
    }

    fun getEventStream(userId: String): Flux<UserEvent> {
        return sink.asFlux()
            .filter { it.userId == userId }
    }
}
```

### 4.4 Connection Manager

```kotlin
@Singleton
class SseConnectionManager(
    private val maxConnectionsPerEndpoint: Int = 3,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(SseConnectionManager::class)
    private val connections = ConcurrentHashMap<String, ConcurrentLinkedDeque<SseConnection>>()

    fun registerConnection(endpoint: String, connection: SseConnection) {
        val endpointConnections = connections.computeIfAbsent(endpoint) { ConcurrentLinkedDeque() }

        // Evict oldest if at capacity
        while (endpointConnections.size >= maxConnectionsPerEndpoint) {
            val evicted = endpointConnections.pollFirst()
            evicted?.close()
            runBlocking {
                out.warn("sse_connection_evicted",
                    Val(endpoint, ValType.STRING_USER_AGNOSTIC))
            }
        }

        endpointConnections.addLast(connection)
    }

    fun removeConnection(endpoint: String, connection: SseConnection) {
        connections[endpoint]?.remove(connection)
    }
}
```

### 4.5 Stale Connection Detection via Heartbeat

Heartbeats serve dual purpose:
1. **Keepalive**: Prevents proxy/LB idle timeouts
2. **Stale detection**: Failed write to dead socket triggers cleanup

```
Server sends heartbeat comment every 15 seconds
         ↓
    Connection alive?
         ├─ Yes → Comment ignored by EventSource, idle timers reset
         └─ No (TCP dead) → Write throws IOException
                              ↓
                         doOnError callback fires
                              ↓
                         Connection removed from subscribers
```

**Server-side:**
```kotlin
val keepAlive = Flux.interval(Duration.ofSeconds(15))
    .map { Event.of<Any>(null).comment("keepalive") }
```

**Client-side stale detection (60s threshold):**
```typescript
let lastEventTime = Date.now();

eventSource.onmessage = (msg) => {
  lastEventTime = Date.now();
};

const staleCheckInterval = setInterval(() => {
  if (Date.now() - lastEventTime > 60_000) {
    console.warn('SSE stream appears stale, forcing reconnect');
    eventSource.close();
  }
}, 30_000);
```

## Event Flow Diagram

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                              Event Sources                                       │
└──────────────────────┬───────────────────────────────────────────────────────────┘
                       │
                       ▼
            ┌─────────────────────────────────────────────────────────┐
            │        KernelInternalAPI / Implementation Logic          │
            │  - Emits existing events (e.g., FocusedNoteChangedEvent) │
            └───────────────────────────┬─────────────────────────────┘
                                        │
                                        ▼
              ┌────────────────────────────────────────────────────┐
              │                    EventSystem                      │
              │  (existing central event hub - NO changes needed)   │
              └────────────────────────────┬───────────────────────┘
                                           │
              ┌────────────────────────────┴────────────────────────┐
              │                                                     │
              ▼                                                     ▼
   ┌───────────────────────────┐                     ┌───────────────────────────┐
   │ ThorgMainWebviewListener  │                     │ ThorgExtHostListener      │
   │ Converts to SSE wire      │                     │ Converts to SSE wire      │
   │ format → emits to sink    │                     │ format → emits to sink    │
   └────────────┬──────────────┘                     └────────────┬──────────────┘
                │                                                 │
                ▼                                                 ▼
   /vsc/sse/per-view/thorg-main-webview                  /vsc/sse/per-view/thorg-ext-host
```

## Acceptance Criteria

- [x] SSE listeners subscribe to EventSystem
- [x] Event conversion to SSE wire format works
- [x] Heartbeat comments sent every 15 seconds
- [x] Event drops logged via `tryEmitNext()` failure handling (directBestEffort per d05)

## Deferred (YAGNI for local-first)

The following items were deferred based on PARETO/YAGNI analysis for local-first architecture:

- `SseConnectionManager` with max connections per endpoint - Connection explosion unlikely in local VSCode extension
- Client-side stale detection - Belongs to Phase 6 (TypeScript Client)
