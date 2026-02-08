# D04: SSE Listeners Subscribe to Existing Events

## Decision

SSE listeners subscribe to **existing event types** (e.g., `EventType.FocusedNoteChanged`) and convert them to SSE wire format. No modification to domain events.

## Rationale

1. **Reuses existing events**: No modification to existing events like `FocusedNoteChangedEvent`
2. **Separation of concerns**: SSE routing is a delivery concern handled at the listener level
3. **Flexible**: Different SSE streams can subscribe to different event types
4. **Clean domain**: Domain events don't know about SSE streams

## Why NOT Add `sseDestinationStreams` to Events?

- Existing events are emitted by internal logic that shouldn't know about SSE streams
- SSE routing is a **delivery** concern, not a **domain** concern
- Keeps events clean and reusable for non-SSE consumers

## Pattern

```kotlin
@Singleton
class ThorgMainWebviewSseListener(
    private val eventSystem: EventSystem,
    private val sseEventIdFactory: SseEventIdFactory,
) {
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
    }

    fun stream(): Flux<SseEvent> = sink.asFlux()
}
```

## No-Echo-Back Handling

If a specific stream should NOT receive an event (e.g., the source of the focus change):
1. Add optional metadata to event (e.g., `sourceClientId`)
2. Filter at SSE listener level based on that metadata
