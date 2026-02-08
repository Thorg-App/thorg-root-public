# Phase 4: Event Broadcasting - Implementation Plan

## Executive Summary

After thorough analysis of the current implementation against the acceptance criteria, **Phase 4 is essentially complete**. The remaining items (`SseConnectionManager` and sink type change) should be **deferred or removed** based on PARETO/KISS/YAGNI principles.

---

## 1. Problem Understanding

### Current State Analysis

**Already Implemented (Phases 1-3):**
| Component | Location | Status |
|-----------|----------|--------|
| `SseEventBroadcaster` interface + impl | `kotlin-jvm/thorgServer/.../sse/SseEventBroadcaster.kt` | Complete |
| `SseInternalEventBridge` | `kotlin-jvm/thorgServer/.../sse/SseInternalEventBridge.kt` | Complete |
| `SseEventIdFactory` | Phase 1 | Complete |
| `ThorgMainWebviewSseController` | `kotlin-jvm/thorgServer/.../controller/sse/` | Complete |
| `ThorgExtHostSseController` | `kotlin-jvm/thorgServer/.../controller/sse/` | Complete |
| Heartbeat (15s interval) | Both controllers | Complete |
| Unit tests | `SseEventBroadcasterTest`, `SseInternalEventBridgeTest` | Complete |
| Integration test | `ThorgMainWebviewSseControllerIntegTest` | Complete |

### Acceptance Criteria Review

| Criterion | Status | Evidence |
|-----------|--------|----------|
| SSE listeners subscribe to EventSystem | **DONE** | `SseInternalEventBridge.init()` registers listener via `thorgKernel.registerEventListener()` |
| Event conversion to SSE wire format works | **DONE** | `SseInternalEventBridge.broadcastToStream()` converts `FocusedNoteChangedEvent` to `NoteInFocusSseEvent` |
| `SseConnectionManager` tracks connections per endpoint | **NOT DONE** | No implementation exists |
| Max 3 connections per endpoint with oldest-eviction | **NOT DONE** | See analysis below |
| Heartbeat comments sent every 15 seconds | **DONE** | `HEARTBEAT_INTERVAL = Duration.ofSeconds(15)` in both controllers |
| Client-side stale detection documented | **PARTIALLY** | TypeScript code snippet in task doc, but no dedicated client doc |

---

## 2. Analysis: Is `SseConnectionManager` Essential?

### Context
- **Local-first application**: VSCode extension connects to localhost thorg-server
- **Typical usage**: 1-2 connections (main webview + ext-host), rarely 3
- **Single user**: No multi-tenant concerns
- **Existing protection**: Reactor's backpressure handling via `onBackpressureBuffer()`

### YAGNI Assessment

| Factor | Analysis |
|--------|----------|
| **Problem frequency** | How often will a user have >3 SSE connections to the same endpoint? **Extremely rare** in local-first VSCode extension |
| **Impact of problem** | If it happens, what's the consequence? **Minor** - extra memory/CPU for unused connections |
| **Natural limit** | VSCode has limited webviews; user won't accidentally spawn 10 SSE connections |
| **Complexity cost** | Connection tracking, eviction logic, thread-safety, tests | **Moderate** |

### Verdict: **YAGNI - Remove from Phase 4**

The `SseConnectionManager` adds complexity without solving a real problem in the current local-first architecture. The 80/20 principle strongly suggests deferring this.

**Recommendation**: Move to follow-up work or remove entirely. If future requirements (e.g., multi-user, cloud deployment) emerge, revisit then.

---

## 3. Analysis: Sink Type - `directBestEffort()` vs `onBackpressureBuffer()`

### Decision d05 Specifies `directBestEffort()`

The rationale in `d05-best-effort-delivery.md`:
> "Use `Sinks.many().multicast().directBestEffort()` for all events. No buffering."
> - Single client (VSCode extension)
> - No buffering complexity, no memory concerns
> - Drops logged via `tryEmitNext()` failure

### Current Implementation Uses `onBackpressureBuffer()`

```kotlin
// SseEventBroadcasterImpl.kt
private fun getOrCreateSink(streamId: SseStreamId): Sinks.Many<SseEvent> {
    return sinks.computeIfAbsent(streamId) {
        Sinks.many().multicast().onBackpressureBuffer()
    }
}
```

### Assessment

| Strategy | Pros | Cons |
|----------|------|------|
| `directBestEffort()` | No memory growth, explicit drop logging | Potential drops if client slow |
| `onBackpressureBuffer()` | No drops, simple | Unbounded memory growth risk |

**For localhost single-client**: Either works fine. The practical difference is minimal.

**Consistency with decision doc**: The implementation deviates from d05 without documented rationale.

### Verdict: **Minor deviation - Document or align**

Two options:
1. **Align with d05**: Change to `directBestEffort()` (simple one-line change)
2. **Document deviation**: Add comment explaining why `onBackpressureBuffer()` was chosen

**Recommendation**: Align with d05. The change is trivial and maintains documentation consistency.

---

## 4. Client-Side Stale Detection Documentation

The task doc includes TypeScript code for stale detection but it's embedded in the phase 4 task document, not in a client-facing location.

**Status**: This belongs to Phase 6 (TypeScript Client) rather than Phase 4. The current documentation in the task doc is sufficient as a design reference.

---

## 5. Recommended Actions

### Option A: Mark Phase 4 Complete (Recommended)

1. **Update acceptance criteria** in `04-event-broadcasting.md`:
   - Remove `SseConnectionManager` criteria (YAGNI)
   - Add note that connection management is deferred to follow-up

2. **Align sink type with d05** (optional but recommended):
   ```kotlin
   // Change in SseEventBroadcasterImpl.getOrCreateSink()
   Sinks.many().multicast().directBestEffort()  // was: onBackpressureBuffer()
   ```

3. **Move task doc** from `tasks/todo/` to `tasks/done/`

### Option B: Implement `SseConnectionManager` (Not Recommended)

If stakeholders insist on connection management, here's the minimal design:

```kotlin
@Singleton
class SseConnectionManager(
    private val maxConnectionsPerStream: Int = 3,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(SseConnectionManager::class)
    
    // Track active disposables per stream
    private val connections = ConcurrentHashMap<SseStreamId, ConcurrentLinkedDeque<Disposable>>()
    
    fun registerConnection(streamId: SseStreamId, disposable: Disposable) {
        val queue = connections.computeIfAbsent(streamId) { ConcurrentLinkedDeque() }
        
        // Evict oldest if at capacity
        while (queue.size >= maxConnectionsPerStream) {
            queue.pollFirst()?.dispose()
            runBlocking { out.warn("sse_connection_evicted", Val(streamId.name, ValType.SSE_STREAM_ID)) }
        }
        
        queue.addLast(disposable)
    }
    
    fun removeConnection(streamId: SseStreamId, disposable: Disposable) {
        connections[streamId]?.remove(disposable)
    }
}
```

**But this requires controller changes** to track disposables, adding complexity for dubious value.

---

## 6. Updated Acceptance Criteria (Proposed)

```markdown
## Acceptance Criteria

- [x] SSE listeners subscribe to EventSystem
- [x] Event conversion to SSE wire format works  
- [x] Heartbeat comments sent every 15 seconds
- [x] Event drops logged via `tryEmitNext()` failure handling
- [ ] ~~`SseConnectionManager` tracks connections per endpoint~~ *Deferred - YAGNI for local-first*
- [ ] ~~Max 3 connections per endpoint with oldest-eviction~~ *Deferred - YAGNI for local-first*
- [ ] ~~Client-side stale detection documented~~ *Moved to Phase 6 (TypeScript Client)*
```

---

## 7. Open Questions for Stakeholder

**#QUESTION_FOR_HUMAN**: 

1. Do you agree that `SseConnectionManager` should be deferred/removed based on YAGNI for the local-first architecture?

2. Should I apply the sink type change from `onBackpressureBuffer()` to `directBestEffort()` to align with decision d05?

3. Is it acceptable to mark Phase 4 as complete after updating the acceptance criteria and optionally fixing the sink type?

---

## Summary

| Item | Recommendation | Effort |
|------|----------------|--------|
| `SseConnectionManager` | Defer/Remove (YAGNI) | N/A |
| Sink type alignment | Change to `directBestEffort()` | 5 min |
| Update acceptance criteria | Remove/defer connection mgmt | 5 min |
| Mark phase complete | Move to `tasks/done/` | 1 min |

**Total effort if proceeding with Option A**: ~15 minutes
