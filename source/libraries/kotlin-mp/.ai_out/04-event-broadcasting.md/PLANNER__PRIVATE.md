# PLANNER Private State - Phase 4 Event Broadcasting

## Analysis Complete: 2026-01-20

### Key Findings

1. **Core functionality is already implemented**:
   - `SseEventBroadcaster` + `SseEventBroadcasterImpl` - working
   - `SseInternalEventBridge` - bridges kernel events to SSE
   - Both SSE controllers with 15s heartbeat - working
   - Full test coverage exists

2. **Missing items are YAGNI**:
   - `SseConnectionManager` - not needed for local-first single-user
   - Connection eviction logic - unnecessary complexity

3. **Minor deviation found**:
   - Decision d05 specifies `directBestEffort()` but impl uses `onBackpressureBuffer()`
   - Low impact, but should be aligned for consistency

### Files Examined

- `/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventBroadcaster.kt`
- `/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseInternalEventBridge.kt`
- `/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseController.kt`
- `/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseEventBroadcasterTest.kt`
- `/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/SseInternalEventBridgeTest.kt`
- `/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseControllerIntegTest.kt`
- `/doc/plan/sse/decisions_why/d04-event-routing-strategy.md`
- `/doc/plan/sse/decisions_why/d05-best-effort-delivery.md`
- `/doc/plan/sse/tasks/todo/04-event-broadcasting.md`

### Awaiting Human Decision

Questions posed in public plan:
1. Agree to defer `SseConnectionManager`?
2. Apply sink type fix?
3. Mark phase complete?

### Next Steps (depending on human response)

If YES to all:
1. Change sink type in `SseEventBroadcasterImpl.getOrCreateSink()` 
2. Update `04-event-broadcasting.md` acceptance criteria
3. Move `04-event-broadcasting.md` to `tasks/done/`

If NO to deferring SseConnectionManager:
1. Design minimal connection tracking
2. Modify controllers to track connections
3. Add tests
4. (Not recommended - adds complexity for no real value)

### Sink Type Change Location

File: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventBroadcaster.kt`
Method: `SseEventBroadcasterImpl.getOrCreateSink()`
Line: ~57

Change from:
```kotlin
Sinks.many().multicast().onBackpressureBuffer()
```
To:
```kotlin
Sinks.many().multicast().directBestEffort()
```
