# Implementation Plan: SSE Review Feedback

## Status: FINALIZED

**Ready for Implementation**

All four phases approved after human review. The plan has been reviewed and refined based on feedback.

---

## Problem Understanding

This plan addresses four review feedback items for the SSE (Server-Sent Events) implementation:

1. **Naming**: Rename `timestampMillis` to `timestampEventCreatedMillis` for clarity
2. **Documentation**: Add documentation explaining why Reactor Flux is used instead of Kotlin Flow
3. **OCP Refactoring**: Make `SseInternalEventBridge` extensible for new event types
4. **DRY Controllers**: Extract duplicated code from SSE controllers

### Constraints
- Maintain existing SSE functionality (no breaking changes to wire protocol)
- Follow project principles: DRY, SRP, OCP, KISS
- Layering: `thorgCore` must NOT know about SSE details (SSE is a server-layer concern)

### Assumptions
- The rename should propagate to all `SseEvent` implementations
- OCP refactoring focuses on making it easy to add new internal events that map to SSE

---

## Phase 1: Rename `timestampMillis` to `timestampEventCreatedMillis`

### Goal
Improve naming clarity by making the timestamp's meaning explicit.

### Components Affected
- `thorgCoreShared/.../sse/SseEvent.kt` (interface)
- `thorgCoreShared/.../sse/NoteInFocusSseEvent.kt`
- `thorgCoreShared/.../sse/SseConnectedEvent.kt`
- `thorgCoreShared/.../sse/SseErrorEvent.kt`
- `thorgCoreShared/.../sse/SseHeartbeatEvent.kt`
- `kotlin-jvm/thorgServer/.../sse/SseFluxBuilder.kt` (usages)
- `kotlin-jvm/thorgServer/.../sse/SseInternalEventBridge.kt` (usages)

### Key Steps
1. Rename property in `SseEvent` interface from `timestampMillis` to `timestampEventCreatedMillis`
2. Rename override in `NoteInFocusSseEvent.kt`
3. Rename override in `SseConnectedEvent.kt`
4. Rename override in `SseErrorEvent.kt`
5. Rename override in `SseHeartbeatEvent.kt`
6. Update usages in `SseFluxBuilder.kt` (search for `timestampMillis =`)
7. Update usages in `SseInternalEventBridge.kt`
8. Update KDoc on interface property to reflect the new name

### Implementation Note
Consider using Serena's `rename_symbol` tool if available for safer, more thorough refactoring.

### Dependencies
None (can be done first).

### Verification
- Build succeeds: `./gradlew thorgCoreShared:compileKotlinJvm thorgServer:compileKotlinJvm`
- Existing tests pass

---

## Phase 2: Add Flux vs Flow Documentation

### Goal
Document WHY Reactor Flux is used instead of Kotlin Flow in `SseEventBroadcaster`.

### Components Affected
- `kotlin-jvm/thorgServer/.../sse/SseEventBroadcaster.kt`
- `kotlin-jvm/thorgServer/.../sse/SseFluxBuilder.kt` (reference comment)

### Key Steps
1. Add KDoc to the `SseEventBroadcaster` interface explaining the design choice
2. Add reference comment in `SseFluxBuilder`: `// See SseEventBroadcaster KDoc for rationale on Flux vs Flow choice`
3. The documentation should cover:
   - Micronaut's SSE API requires `Flux<Event<T>>` return type
   - Converting Flow to Flux adds complexity with no benefit for this localhost single-client scenario
   - The `Sinks.many().multicast().directBestEffort()` strategy is appropriate because:
     - No unbounded buffering risk
     - Explicit drop handling with logging
     - Single-client localhost context

### Suggested Documentation

```kotlin
/**
 * Manages SSE event broadcasting to multiple subscribers.
 *
 * ## Why Flux Instead of Kotlin Flow?
 *
 * This interface uses Reactor `Flux` rather than Kotlin `Flow` because:
 *
 * 1. **Micronaut SSE API Requirement**: Micronaut's SSE endpoints return `Flux<Event<T>>`.
 *    Using Flux directly avoids conversion overhead.
 *
 * 2. **No Benefit from Flow Conversion**: For this localhost single-client scenario,
 *    converting between Flow and Flux via `kotlinx-coroutines-reactor` adds complexity
 *    without providing meaningful benefits.
 *
 * 3. **Reactor Sinks Integration**: The `Sinks.Many` API provides `directBestEffort()`
 *    which handles backpressure appropriately for our use case - explicit drops with
 *    logging rather than unbounded buffering.
 */
```

### Dependencies
None.

### Verification
- Build succeeds
- Documentation renders correctly in IDE

---

## Phase 3: Refactor for OCP (Open/Closed Principle)

### Goal
Make `SseInternalEventBridge` extensible so new internal events can be mapped to SSE without modifying the bridge's core logic.

### Justification
> **Design Note**: This abstraction is justified by upcoming planned additions to the SSE event system, including markdown content change events. The translator pattern enables adding new event types without modifying the bridge.

### High-Level Architecture

```
+------------------+     +------------------------+     +------------------+
|   ThorgKernel    |---->| SseInternalEventBridge |---->| SseEventBroadcaster |
| (emits Event)    |     | (routes to handlers)   |     | (broadcasts SSE)   |
+------------------+     +------------------------+     +------------------+
                                    |
                         +----------+----------+
                         |                     |
                   +-----v-----+         +-----v-----+
                   | Handler A |         | Handler B |
                   | (Focus)   |         | (Markdown)|
                   +-----------+         +-----------+
```

### Design Decisions

**Why not add `targetStreams` to `Event` class?**
- Violates layering: `thorgCore` (where `Event` lives) should not know about SSE (a server concern)
- Would couple the core event model to a specific transport mechanism

**Selected Approach: Handler Registration Pattern**
- Create `SseEventTranslator<E: Event>` interface
- Each translator:
  - Declares which `EventType` it handles
  - Declares which `SseStreamId`s it targets
  - Translates the internal event to an `SseEvent`
- `SseInternalEventBridge` becomes a coordinator that:
  - Listens to all registered event types
  - Routes events to the appropriate translator
  - Broadcasts the resulting `SseEvent` to declared streams

### Components Affected
- `kotlin-jvm/thorgServer/.../sse/SseInternalEventBridge.kt` (refactor)
- NEW: `kotlin-jvm/thorgServer/.../sse/SseEventTranslator.kt` (interface)
- NEW: `kotlin-jvm/thorgServer/.../sse/FocusedNoteChangedSseTranslator.kt` (handler)

### Key Steps

1. **Create `SseEventTranslator` interface**

```kotlin
// kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventTranslator.kt

package com.thorg.server.sse

import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId

/**
 * Translates internal ThorgKernel events to SSE events for specific streams.
 *
 * Implement this interface to add new event types to the SSE broadcast system
 * without modifying the core bridge logic (OCP).
 *
 * Design Note: Using translator pattern for OCP compliance.
 * Justified by planned additions: markdown content change events (and potentially others).
 *
 * @param E The specific Event subtype this translator handles
 */
interface SseEventTranslator<E : Event> {
    /** The event type this translator handles */
    val eventType: EventType

    /** The SSE streams this event should be broadcast to */
    val targetStreams: Set<SseStreamId>

    /**
     * Translate the internal event to an SSE event.
     *
     * @param event The internal event to translate
     * @param streamId The target stream for this translation
     * @param eventIdFactory Factory for generating SSE event IDs
     * @return The SSE event to broadcast
     */
    fun translate(
        event: E,
        streamId: SseStreamId,
        eventIdFactory: SseEventIdFactory,
    ): SseEvent
}
```

2. **Create `FocusedNoteChangedSseTranslator`**

```kotlin
// kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/FocusedNoteChangedSseTranslator.kt

package com.thorg.server.sse

import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.FocusedNoteChangedEvent
import com.thorg.core.shared.sse.NoteInFocusSseEvent
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId
import jakarta.inject.Singleton

/**
 * Translates [FocusedNoteChangedEvent] to [NoteInFocusSseEvent] for SSE broadcast.
 *
 * Targets both ThorgMainWebview and ThorgExtHost streams - both need to know
 * when the focused note changes to update their UI accordingly.
 */
@Singleton
class FocusedNoteChangedSseTranslator : SseEventTranslator<FocusedNoteChangedEvent> {
    override val eventType: EventType = EventType.FocusedNoteChanged

    override val targetStreams: Set<SseStreamId> = setOf(
        SseStreamId.ThorgMainWebview,
        SseStreamId.ThorgExtHost,
    )

    override fun translate(
        event: FocusedNoteChangedEvent,
        streamId: SseStreamId,
        eventIdFactory: SseEventIdFactory,
    ): SseEvent {
        return NoteInFocusSseEvent(
            eventId = eventIdFactory.nextId(streamId),
            timestampEventCreatedMillis = System.currentTimeMillis(),
            noteId = event.newNoteId,
            previousNoteId = event.previousNoteId,
        )
    }
}
```

3. **Refactor `SseInternalEventBridge`**

The bridge should:
- Inject all `SseEventTranslator` instances (Micronaut auto-collects via `List<SseEventTranslator<*>>`)
- Build a map of `EventType` -> `SseEventTranslator`
- Register for all event types the translators handle
- Route incoming events to the appropriate translator

```kotlin
// Refactored SseInternalEventBridge.kt

@Context
@Singleton
class SseInternalEventBridge(
    private val thorgKernel: ThorgKernel,
    private val broadcaster: SseEventBroadcaster,
    private val eventIdFactory: SseEventIdFactory,
    private val translators: List<SseEventTranslator<*>>,  // Micronaut injects all implementations
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(SseInternalEventBridge::class)
    private lateinit var eventListener: EventListener

    // Map EventType to its translator for O(1) lookup
    private val translatorMap: Map<EventType, SseEventTranslator<*>> by lazy {
        translators.associateBy { it.eventType }
    }

    @PostConstruct
    fun init() {
        runBlocking {
            eventListener = createEventListener()
            thorgKernel.registerEventListener(eventListener)
            out.info("sse_bridge_registered")
        }
    }

    @PreDestroy
    fun cleanup() {
        runBlocking {
            thorgKernel.unregisterEventListener(eventListener)
            out.info("sse_bridge_unregistered")
        }
    }

    private fun createEventListener(): EventListener {
        val eventTypes = translators.map { it.eventType }.toSet()
        return EventListenerImpl(
            sourceComponentName = "SseInternalEventBridge",
            eventTypes = eventTypes,
            eventHandler = { event -> handleEvent(event) },
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun handleEvent(event: Event) {
        val translator = translatorMap[event.eventType] as? SseEventTranslator<Event>
            ?: return  // No translator registered for this event type

        for (streamId in translator.targetStreams) {
            val sseEvent = translator.translate(event, streamId, eventIdFactory)
            broadcaster.broadcast(streamId, sseEvent)
        }
    }
}
```

### Dependencies
- Phase 1 should be completed first (for the renamed timestamp field)

### Verification
- Build succeeds
- Existing SSE functionality works (focused note change events still broadcast to both streams)
- Unit test: Mock translator is called with correct parameters

---

## Phase 4: DRY up SSE Controllers

### Goal
Extract duplicated logging code from `ThorgExtHostSseController` and `ThorgMainWebviewSseController` into `SseFluxBuilder` for consistency.

### Design Decisions

**Can we use `suspend` on controller methods?**
- **No**, because the return type is `Flux<Event<SseEvent>>` (Reactor type)
- Micronaut uses `suspend` for methods returning domain objects where Micronaut wraps them in reactive types internally
- For SSE, we return the Flux directly, so the method cannot be suspend
- Add a WHY comment explaining this in the controllers

**DRY approach:**
- The controllers differ only in:
  - Controller path (`@Controller(...)`)
  - `STREAM_ID` constant
- The `fluxBuilder.build()` already encapsulates most logic
- Move the pre-Flux logging into `SseFluxBuilder` for consistent logging

### Components Affected
- `kotlin-jvm/thorgServer/.../controller/sse/ThorgExtHostSseController.kt`
- `kotlin-jvm/thorgServer/.../controller/sse/ThorgMainWebviewSseController.kt`
- `kotlin-jvm/thorgServer/.../sse/SseFluxBuilder.kt`

### Key Steps

1. **Update `SseFluxBuilder.build()` to handle the logging**

```kotlin
// In SseFluxBuilder.kt

/**
 * Creates an SSE stream with heartbeats, error handling, and lifecycle logging.
 *
 * // See SseEventBroadcaster KDoc for rationale on Flux vs Flow choice
 *
 * @param streamId The SSE stream identifier
 * @param requestId The HTTP request ID for correlation in logs
 * @param out The Out instance for logging (owned by caller)
 */
fun build(streamId: SseStreamId, requestId: String, out: Out): Flux<Event<SseEvent>> {
    // Log stream start here (moved from controllers for DRY)
    runBlocking {
        out.info(
            "sse_stream_started",
            Val(requestId, ValType.HTTP_REQUEST_ID),
            Val(streamId.name, ValType.SSE_STREAM_ID),
        )
    }

    // ... rest of existing implementation
}
```

2. **Simplify controllers**

```kotlin
// ThorgExtHostSseController.kt

@Controller(ThorgServerConstants.Sse.PerView.THORG_EXT_HOST)
class ThorgExtHostSseController(
    private val fluxBuilder: SseFluxBuilder,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(ThorgExtHostSseController::class)

    /**
     * SSE stream endpoint for VSCode extension host.
     *
     * Note: This method is NOT suspend because it returns a Reactor Flux directly.
     * Micronaut suspend functions are for methods returning domain objects that
     * Micronaut wraps in reactive types. For SSE, we provide the Flux ourselves.
     *
     * CRITICAL: Request ID must be captured here, BEFORE returning the Flux,
     * because Micronaut's ServerRequestContext is not available inside Flux operators.
     */
    @Get(produces = [MediaType.TEXT_EVENT_STREAM])
    fun stream(request: HttpRequest<*>): Flux<Event<SseEvent>> {
        val requestId = request.getAttribute(REQUEST_ID_ATTRIBUTE, String::class.java)
            .orElse("unknown")
        return fluxBuilder.build(SseStreamId.ThorgExtHost, requestId, out)
    }
}
```

```kotlin
// ThorgMainWebviewSseController.kt

@Controller(ThorgServerConstants.Sse.PerView.THORG_MAIN_WEBVIEW)
class ThorgMainWebviewSseController(
    private val fluxBuilder: SseFluxBuilder,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(ThorgMainWebviewSseController::class)

    /**
     * SSE stream endpoint for main Thorg webview.
     *
     * Note: This method is NOT suspend because it returns a Reactor Flux directly.
     * Micronaut suspend functions are for methods returning domain objects that
     * Micronaut wraps in reactive types. For SSE, we provide the Flux ourselves.
     *
     * CRITICAL: Request ID must be captured here, BEFORE returning the Flux,
     * because Micronaut's ServerRequestContext is not available inside Flux operators.
     */
    @Get(produces = [MediaType.TEXT_EVENT_STREAM])
    fun stream(request: HttpRequest<*>): Flux<Event<SseEvent>> {
        val requestId = request.getAttribute(REQUEST_ID_ATTRIBUTE, String::class.java)
            .orElse("unknown")
        return fluxBuilder.build(SseStreamId.ThorgMainWebview, requestId, out)
    }
}
```

3. **Remove the now-redundant companion objects and duplicate logging code from controllers**

### Dependencies
- Can be done in parallel with Phases 1-3

### Verification
- Build succeeds
- SSE streams still work correctly
- Logging still occurs at stream start

---

## Testing Strategy

### Unit Tests
1. **Phase 1**: No new tests needed - existing tests verify behavior
2. **Phase 2**: N/A (documentation only)
3. **Phase 3**:
   - Test `FocusedNoteChangedSseTranslator.translate()` produces correct `NoteInFocusSseEvent`
   - Test `SseInternalEventBridge` routes to correct translator
   - Test translator with multiple target streams broadcasts to all
4. **Phase 4**: No new tests needed - existing tests verify behavior

### Integration Tests
- Existing SSE integration tests should pass
- Manual verification: Focused note change events still appear in both SSE streams

### Edge Cases
- Empty translator list (bridge should handle gracefully)
- Event type with no registered translator (should be ignored silently)

---

## Summary of Files to Modify

| File | Phase | Change Type |
|------|-------|-------------|
| `thorgCoreShared/.../sse/SseEvent.kt` | 1 | Rename property |
| `thorgCoreShared/.../sse/NoteInFocusSseEvent.kt` | 1 | Rename property |
| `thorgCoreShared/.../sse/SseConnectedEvent.kt` | 1 | Rename property |
| `thorgCoreShared/.../sse/SseErrorEvent.kt` | 1 | Rename property |
| `thorgCoreShared/.../sse/SseHeartbeatEvent.kt` | 1 | Rename property |
| `kotlin-jvm/thorgServer/.../sse/SseFluxBuilder.kt` | 1, 2, 4 | Update usage, add reference comment, add logging |
| `kotlin-jvm/thorgServer/.../sse/SseInternalEventBridge.kt` | 1, 3 | Update usage, refactor |
| `kotlin-jvm/thorgServer/.../sse/SseEventBroadcaster.kt` | 2 | Add documentation |
| `kotlin-jvm/thorgServer/.../sse/SseEventTranslator.kt` | 3 | NEW file |
| `kotlin-jvm/thorgServer/.../sse/FocusedNoteChangedSseTranslator.kt` | 3 | NEW file |
| `kotlin-jvm/thorgServer/.../controller/sse/ThorgExtHostSseController.kt` | 4 | Simplify |
| `kotlin-jvm/thorgServer/.../controller/sse/ThorgMainWebviewSseController.kt` | 4 | Simplify |

---

## Recommended Implementation Order

1. **Phase 1** (Naming) - Simple, low risk, provides foundation
2. **Phase 2** (Documentation) - Independent, can be done anytime
3. **Phase 4** (DRY Controllers) - Independent, simple refactoring
4. **Phase 3** (OCP Refactoring) - Most complex, depends on Phase 1

Phases 1, 2, and 4 can be committed separately. Phase 3 should be a single commit.

---

## Acceptance Criteria

### Phase 1
- [ ] `timestampMillis` renamed to `timestampEventCreatedMillis` in interface and all implementations
- [ ] All usages updated
- [ ] Build passes

### Phase 2
- [ ] KDoc added to `SseEventBroadcaster` explaining Flux vs Flow choice
- [ ] Reference comment added to `SseFluxBuilder`
- [ ] Documentation covers Micronaut API requirement, conversion overhead, and Sinks strategy

### Phase 3
- [ ] `SseEventTranslator` interface created with WHY comment about upcoming event types
- [ ] `FocusedNoteChangedSseTranslator` implements the interface with correct target streams
- [ ] `SseInternalEventBridge` uses translator pattern
- [ ] Adding a new event type requires only creating a new translator (no bridge modification)
- [ ] Existing SSE functionality unchanged

### Phase 4
- [ ] Logging code moved from controllers to `SseFluxBuilder.build()`
- [ ] WHY comment added to controllers explaining non-suspend design
- [ ] Controllers are minimal (delegating to `SseFluxBuilder`)
- [ ] Build passes
