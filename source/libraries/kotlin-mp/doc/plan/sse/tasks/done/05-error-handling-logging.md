# Phase 5: Error Handling & Logging

## Objective

Implement two-phase error handling and structured logging for SSE streams.

## Related Decisions

- [d08-observability-logging](../../decisions_why/d08-observability-logging.md)

## Tasks

### 5.1 Two-Phase Error Handling

```
┌─────────────────────────────────────────────────────────────────┐
│ PHASE 1: Pre-Stream (HTTP context available)                    │
│                                                                  │
│   if (invalid input) throw BadRequestException()                │
│        ↓                                                        │
│   GlobalExceptionHandler returns HTTP 400/500                   │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│ PHASE 2: In-Stream (HTTP headers already sent as 200)           │
│                                                                  │
│   Errors → Event.of(SseErrorEvent(...)).name("error")           │
│        ↓                                                        │
│   Client receives error event, handles accordingly              │
└─────────────────────────────────────────────────────────────────┘
```

### 5.2 Structured Error Events

Implementation: `SseErrorEvent` data class (not `SseMessage` wrapper - KISS decision)

```kotlin
@OmniExport
@Serializable
data class SseErrorEvent(
    override val eventId: SseEventId,
    override val timestampMillis: Long,
    val code: String,
    val message: String,
    override val eventType: String = SseEventTypes.ERROR,
) : SseEvent
```

### 5.3 SseFluxBuilder (DRY Refactor)

Extracted common SSE stream logic into `SseFluxBuilder`:
- Heartbeat comments (15s interval)
- Event mapping to Micronaut `Event` objects
- Lifecycle logging (`sse_stream_started`, `sse_stream_closed`, `sse_stream_error`)
- Error handling: emits `SseErrorEvent` before closing stream

### 5.4 Request Correlation

Request ID captured at controller entry before reactive context (already implemented in Phase 3).

### 5.5 runBlocking for Reactor-to-Coroutine Bridge

Used `runBlocking` in Flux callbacks for Out logging (already established pattern).

### 5.6 Logging Integration

Controllers log `sse_stream_started` with request ID and stream ID.
`SseFluxBuilder` handles `sse_stream_closed` and `sse_stream_error`.

## Logged Events

| Event | Description |
|-------|-------------|
| `sse_stream_started` | Stream began (logged in controllers) |
| `sse_stream_closed` | Connection closed (normal or cancelled) |
| `sse_stream_error` | Error occurred during streaming |
| `sse_emit_failed` | Event could not be delivered (in SseEventBroadcasterImpl) |

## Acceptance Criteria

- [x] Pre-stream validation uses GlobalExceptionHandler (existing behavior preserved)
- [x] In-stream errors sent as error events (`SseErrorEvent` emitted via `onErrorResume`)
- [x] Request ID captured and used for correlation (in controllers and SseFluxBuilder)
- [x] All SSE lifecycle events logged with Out/ValType
- [x] `runBlocking` used to bridge Reactor→Coroutine contexts

## Completion Notes

**Completed**: 2026-01-20

### Files Created

**Production:**
- `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/SseErrorEvent.kt` - Error event data class
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseFluxBuilder.kt` - DRY extraction of common SSE stream logic

**Tests:**
- `thorgCoreShared/src/commonTest/kotlin/com/thorg/core/shared/sse/SseErrorEventTest.kt` - Error event tests
- `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseFluxBuilderTest.kt` - Flux builder tests

### Files Modified

- `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/SseEventTypes.kt` - Added `ERROR` constant
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseController.kt` - Uses SseFluxBuilder
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/sse/ThorgExtHostSseController.kt` - Uses SseFluxBuilder

### Implementation Decisions

1. **Rejected `SseMessage` wrapper** - Task doc suggested it, but existing `SseEvent` sealed interface already provides type discrimination. Adding wrapper would require changing all existing code. KISS principle applied.

2. **Added `doOnCancel`** - Discovered that `Flux.interval` never completes, so `doOnComplete` alone wouldn't fire on client disconnect. Added `doOnCancel` to properly log stream closure.

3. **String error codes** - No enum needed; string codes like `"stream_error"` are sufficient for localhost single-client scenario (YAGNI).

4. **`SseFluxBuilder` as `@Singleton`** - Stateless helper, appropriate for DI injection.
