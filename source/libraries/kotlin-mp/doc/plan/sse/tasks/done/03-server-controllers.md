# Phase 3: Server Controllers

## Objective

Implement SSE controller endpoints following the one-endpoint-per-view pattern.

## Related Decisions

- [d03-one-endpoint-per-view](../../decisions_why/d03-one-endpoint-per-view.md)
- [d01-reactor-flux-not-kotlin-flow](../../decisions_why/d01-reactor-flux-not-kotlin-flow.md)

## URL Structure

```
/vsc/sse/per-view/{view-name}    ← Per-view endpoints (one stream per view)
/vsc/sse/shared/{stream-name}    ← Future: shared streams if needed
```

## Tasks

### 3.1 Main Webview Controller

```kotlin
/**
 * SSE endpoint for the main Thorg webview.
 *
 * Events: note focus changes, tree updates.
 */
@Controller("/vsc/sse/per-view/thorg-main-webview")
class ThorgMainWebviewSseController(
    private val webviewEventService: WebviewEventService,
    outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(ThorgMainWebviewSseController::class)

    @Get(produces = [MediaType.TEXT_EVENT_STREAM])
    fun stream(request: HttpRequest<*>): Flux<Event<WebviewEvent>> {
        val requestId = captureRequestId(request)
        logStreamStart(requestId)

        return webviewEventService.stream()
            .map { Event.of(it).id(it.eventId.toString()) }
            .doOnComplete { logStreamEnd(requestId) }
            .onErrorResume { e -> Flux.just(Event.of(WebviewEvent.error(e.message))) }
    }
}
```

### 3.2 Extension Host Controller

```kotlin
/**
 * SSE endpoint for the VSCode extension host.
 *
 * Events: note focus sync from webview.
 */
@Controller("/vsc/sse/per-view/thorg-ext-host")
class ThorgExtHostSseController(
    private val extHostEventService: ExtHostEventService,
    outFactory: OutFactory,
) {
    // Similar structure...
}
```

### 3.3 Basic Controller Pattern

```kotlin
@Controller("/vsc/sse/per-view/my-view")
class MyViewSseController(outFactory: OutFactory) {
    private val out: Out = outFactory.getOutForClass(MyViewSseController::class)

    @Get(produces = [MediaType.TEXT_EVENT_STREAM])
    fun stream(
        request: HttpRequest<*>,
        @QueryValue param: String
    ): Flux<Event<MyEventDto>> {
        // 1. Pre-stream validation (GlobalExceptionHandler catches errors)
        validateInput(param)

        // 2. Capture correlation ID
        val requestId = request.getAttribute(REQUEST_ID_ATTRIBUTE, String::class.java)
            .orElse("unknown")

        // 3. Return streaming Flux
        return eventService.getEventStream()
            .map { Event.of(it).id(it.id.toString()) }
            .doOnComplete { logCompletion(requestId) }
            .doOnError { logError(requestId, it) }
            .onErrorResume { e -> Flux.just(Event.of(MyEventDto.error(e.message))) }
    }
}
```

### 3.4 With Heartbeat (for long-lived connections)

```kotlin
@Get("/stream", produces = [MediaType.TEXT_EVENT_STREAM])
fun streamWithHeartbeat(request: HttpRequest<*>): Flux<Event<Any>> {
    val keepAlive = Flux.interval(Duration.ofSeconds(15))
        .map { Event.of<Any>(null).comment("keepalive") }

    val events = eventService.getEventStream()
        .map { Event.of(it).id(it.id.toString()).name("data") }

    return Flux.merge(events, keepAlive)
}
```

## Why Separate Controllers?

- KDoc on controller documents what that view receives
- Adding new view = adding new controller (no touching existing code)
- Easy to find: "What does editor-view receive?" → look at `EditorViewSseController`

## Acceptance Criteria

- [x] `ThorgMainWebviewSseController` implemented
- [x] `ThorgExtHostSseController` implemented
- [x] Controllers return `Flux<Event<T>>` with `text/event-stream`
- [x] Heartbeat comments merged into stream
- [x] Request ID captured before reactive context

## Completion Notes

**Completed**: 2026-01-20

### Files Created

**Production:**
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventBroadcaster.kt`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseInternalEventBridge.kt`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseController.kt`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/sse/ThorgExtHostSseController.kt`

**Tests:**
- `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseEventBroadcasterTest.kt`
- `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseInternalEventBridgeTest.kt`
- `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseControllerIntegTest.kt`

**Modified:**
- `asgardCore/src/commonMain/kotlin/com/asgard/core/data/value/ValType.kt` - Added `HTTP_REQUEST_ID`, `SSE_STREAM_ID`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt` - Added `Sse.PerView` constants
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventIdFactory.kt` - Added `@Factory` provider

### Implementation Decisions

1. Used `SseEventBroadcaster` + `SseInternalEventBridge` service layer instead of direct event subscription in controllers
2. Bridge converts `FocusedNoteChangedEvent` → `NoteInFocusSseEvent` and broadcasts to both streams
3. `@Context` + `@PostConstruct`/`@PreDestroy` for lifecycle management (follows existing codebase pattern)
