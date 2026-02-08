# IMPLEMENTOR Private Context - Phase 6: TypeScript SSE Client

## Session Summary

Completed implementation of Phase 6: TypeScript SSE Client.

## Phase 6 Implementation Details

### Key File Locations (TypeScript)

- SSE client interface: `thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`
- SSE wiring: `thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`
- SSE client impl: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts`
- React context: `webview/thorg/context/ThorgSSEClientContext.tsx`
- Integration test: `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.integtest.ts`

### Implementation Notes

1. **TypeScript Literal Types**: Kotlin/JS exports `SseEventTypes.NOTE_IN_FOCUS` as `string`, not literal type. Defined TypeScript-side literals:
   ```typescript
   export const SseEventTypeValues = {
     NOTE_IN_FOCUS: 'noteInFocus',
     ERROR: 'error',
   } as const;
   ```

2. **Nullable Conversion**: Kotlin `Nullable<string>` includes `undefined`. Convert at assignment:
   ```typescript
   previousNoteId: event.previousNoteId ?? null
   ```

3. **No outFactory in SSE Context**: Browser context uses console directly. No need for structured logging in SSE client.

4. **Integration Test**: Uses Node.js `http` module because `EventSource` is not available in Node.js.

### Build Commands

```bash
# Build TypeScript projects
cd ${THORG_ROOT}/source/app/thorg-vscode && npx tsc -b

# Full npm compile
cd ${THORG_ROOT}/source/app/thorg-vscode && npm run compile
```

---

## Previous Phase Context (Phase 5): Error Handling & Logging

### Previous Session Summary

Completed implementation of SSE error handling and logging for Phase 5.

## Key Implementation Details

### File Locations

Server SSE components are in: `com.thorg.server.sse`
Controllers are in: `com.thorg.server.controller.sse`
Shared SSE types are in: `com.thorg.core.shared.sse`

### Key Design Decisions

1. **SseFluxBuilder**: `@Singleton` class that encapsulates:
   - Heartbeat creation (15s interval)
   - Event mapping to Micronaut Event
   - Error handling (log + emit SseErrorEvent)
   - Lifecycle logging (doOnComplete, doOnCancel, doOnError)

2. **doOnCancel vs doOnComplete**:
   - `Flux.interval` NEVER completes
   - Client disconnect triggers cancellation, NOT completion
   - Added `doOnCancel` to log stream closure on client disconnect
   - Kept `doOnComplete` for correctness (edge cases)

3. **Error event pattern**:
   ```kotlin
   .onErrorResume { e ->
       val errorEvent = SseErrorEvent(...)
       Flux.just(Event.of<SseEvent>(errorEvent).id(...).name(SseEventTypes.ERROR))
   }
   ```

### SseEventBroadcaster Interface

**Non-suspend interface**: `broadcast` is NOT a suspend function
```kotlin
interface SseEventBroadcaster {
    fun subscribe(streamId: SseStreamId): Flux<SseEvent>
    fun broadcast(streamId: SseStreamId, event: SseEvent)  // NOT suspend
}
```

### Test Patterns

- **SseErrorEventTest**: StringSpec (JS target compatibility) in commonTest
- **SseFluxBuilderTest**: AsgardDescribeSpec with mock broadcasters
  - `MockSseEventBroadcaster`: Allows controlled event emission
  - `ErrorThrowingBroadcaster`: Returns `Flux.error(...)` for error testing

### Review Corrections Applied

1. Method name: `eventIdFactory.nextId(streamId)` not `create()`
2. Added `@Singleton` to `SseFluxBuilder`
3. Removed `HEARTBEAT_INTERVAL` from controllers

## Verification Commands

```bash
# Unit tests
./gradlew thorgCoreShared:jvmTest --tests "com.thorg.core.shared.sse.SseErrorEvent*"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.sse.SseFluxBuilderTest"

# Integration tests
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.sse.ThorgMainWebviewSseControllerIntegTest"

# Full compile
./gradlew thorgCoreShared:compileKotlinJvm thorgCoreShared:compileKotlinJs :kotlin-jvm:thorgServer:compileKotlin
```

## Phase 3 Context (Preserved)

### Micronaut DI Notes

1. **SseEventIdFactory**: Has constructor with default parameter. Micronaut couldn't handle this directly.
   - Added `@Factory` class `SseEventIdFactoryProvider` to provide the bean
   - Location: Same file as SseEventIdFactory

2. **SseInternalEventBridge**: Uses `@Context` + `@PostConstruct`/`@PreDestroy` lifecycle
   - This ensures it starts on server startup (like ServerThorgAppFactory pattern)
   - Uses `runBlocking` for suspend calls in lifecycle methods

### Reactive Patterns Used

1. **Reactor Sinks**: `Sinks.many().multicast().directBestEffort()` for broadcasting
   - Thread-safe via ConcurrentHashMap.computeIfAbsent
   - Events can be lost if broadcast before subscriber is fully attached (acceptable)

2. **Flux Callbacks with suspend functions**: Used `runBlocking` for `Out` logging
   - `doOnComplete`, `doOnError`, `doOnCancel` are not suspend contexts
   - Alternative would be creating non-suspend logging wrapper (more complex)

3. **Heartbeat**: `Event.of<SseEvent>(null).comment("keepalive")`
   - Micronaut Event.comment() is instance method, not static factory
   - 15-second interval per plan

## Phase 2 Context (Preserved)

### Serialization Configuration
eventType requires `encodeDefaults = true` in Json configuration:
```kotlin
val json = Json { encodeDefaults = true }
```

### TypeScript Generation
Run `./gradlew thorgCoreShared:jsBrowserDistribution` to generate .d.ts files.

## Next Phase (Phase 6) Considerations

1. TypeScript client will need to handle SSE connection with EventSource
2. Need to verify JSON serialization format matches what TS client expects
3. SseErrorEvent should be handled by client to display appropriate UI
4. Consider reconnection logic with Last-Event-ID header
