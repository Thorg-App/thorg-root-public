# Implementation Plan: SSE Integration Test Event

## Revision Notes (Iteration 2)

### Required Changes Addressed

1. **FIXED:** Changed `eventIdFactory.create()` to `eventIdFactory.nextId(request.streamId)` in Step 1.5. The `SseEventIdFactory` requires the `streamId` parameter to generate stream-specific sequential IDs.

2. **FIXED:** Updated Step 2.2/2.3 to use optional chaining on ALL handler calls when making handlers optional. Also updated the existing `NOTE_IN_FOCUS` handler call to use `?.` for consistency.

### Optional Improvements - Decisions

1. **ACCEPTED: Skip Step 2.6 (DevThorgServerClient method)** - Using `fetch()` directly in the test is simpler, keeps test code self-contained, and follows 80/20 principle. Step 2.6 removed from plan.

2. **ACCEPTED: Use existing patterns for test file naming** - Good suggestion. Kotlin test classes will follow the `SseIntegTestEvent__XXX__Test` pattern.

---

## Problem Understanding

### Goal
Create a dedicated test-specific SSE event (`SseIntegTestEvent`) and HTTP trigger endpoint to make SSE integration tests more robust and isolated. The current test depends on complex note focusing logic which adds fragility; this approach allows tests to control exactly what is sent and verify exactly what is received.

### Key Requirements
1. New `SseIntegTestEvent` - carries a test payload string
2. New HTTP endpoint - triggers sending an SSE event with specified payload to a specific stream
3. Client-side wiring - TypeScript event type constants and handlers
4. Updated test - uses new trigger endpoint for deterministic testing

### Constraints
- Must follow existing patterns (sealed interface, `@OmniExport`, `@Serializable`)
- Server changes in Kotlin; client changes in TypeScript
- Test-specific event should be clearly identifiable as such (naming)
- No conditional compilation needed - test endpoint in dev path is acceptable

---

## High-Level Architecture

```
+---------------------------------------------------------------------------+
|                           HTTP Trigger Flow                               |
+---------------------------------------------------------------------------+
|                                                                           |
|   Test Client                                                             |
|       |                                                                   |
|       |  POST /dev/sse-trigger-test-event                                |
|       |  body: { streamId: "ThorgMainWebview", payload: "test123" }      |
|       v                                                                   |
|   DevControllerSseTriggerTestEvent                                        |
|       |                                                                   |
|       |  Creates SseIntegTestEvent with payload                          |
|       |  Calls broadcaster.broadcast(streamId, event)                    |
|       v                                                                   |
|   SseEventBroadcaster                                                     |
|       |                                                                   |
|       |  Emits event to subscribed Flux                                  |
|       v                                                                   |
|   SSE Stream (e.g., /sse/per-view/thorg-main-webview)                    |
|       |                                                                   |
|       |  event: sseIntegTestEvent                                        |
|       |  data: { eventId: ..., payload: "test123", ... }                 |
|       v                                                                   |
|   Test Client (EventSource listener)                                      |
|       |                                                                   |
|       |  Verifies payload matches what was sent                          |
|       v                                                                   |
|   Test PASSES                                                             |
|                                                                           |
+---------------------------------------------------------------------------+
```

### Data Flow
1. Test sends HTTP POST with payload + target stream
2. Controller creates `SseIntegTestEvent` and broadcasts to specified stream
3. SSE stream delivers event to connected client
4. Client receives event, verifies payload matches

### Key Interfaces

**Server Side (Kotlin)**:
- `SseIntegTestEvent : SseEvent` - the event type
- `SseEventTypes.SSE_INTEG_TEST_EVENT` - event type constant
- `DevControllerSseTriggerTestEvent` - HTTP endpoint controller
- Request/Response types for the trigger endpoint

**Client Side (TypeScript)**:
- `SseEventTypeValues.SSE_INTEG_TEST_EVENT` - event type constant
- Handler type in `SseEventHandlers` for the new event
- Listener registration in `sseEventWiring.ts`

---

## Implementation Phases

### Phase 1: Server-Side (Kotlin)

**Goal**: Add the new SSE event type and trigger endpoint on the server.

**Components Affected**:
- `thorgCoreShared` - SSE event types and event class (shared/exported)
- `thorgServer` - controller and constants

#### Step 1.1: Add event type constant

**File**: `/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/SseEventTypes.kt`

**Change**: Add new constant:
```kotlin
const val SSE_INTEG_TEST_EVENT = "sseIntegTestEvent"
```

**Acceptance Criteria**: Constant defined, follows naming convention.

#### Step 1.2: Create SseIntegTestEvent class

**File**: `/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/SseIntegTestEvent.kt` (NEW)

**Change**: Create new file with:
```kotlin
package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * SSE event for integration testing.
 *
 * Carries an arbitrary payload string that tests can set and verify.
 * Used by the SSE trigger endpoint to test event delivery without
 * depending on complex business logic.
 */
@OmniExport
@Serializable
data class SseIntegTestEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    /** Arbitrary test payload string. */
    val payload: String,
    override val eventType: String = SseEventTypes.SSE_INTEG_TEST_EVENT,
) : SseEvent
```

**Acceptance Criteria**:
- Implements `SseEvent` sealed interface
- Has `@OmniExport` and `@Serializable` annotations
- Has `payload` field for test data

#### Step 1.3: Add URL path constant for trigger endpoint

**File**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`

**Change**: Add inside `UrlPath.Dev` class:
```kotlin
class SseTriggerTestEvent {
    companion object {
        const val PATH = "${Dev.Companion.PATH}/sse-trigger-test-event"
    }
}
```

**Acceptance Criteria**: Path follows existing Dev path pattern.

#### Step 1.4: Create request/response types

**File**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/SseTriggerTestEventRequest.kt` (NEW)

**Change**:
```kotlin
package com.thorg.serverInterface.data.request

import com.thorg.core.shared.sse.SseStreamId
import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class SseTriggerTestEventRequest(
    /** Which SSE stream to send the event to. */
    val streamId: SseStreamId,
    /** Payload to include in the test event. */
    val payload: String,
)
```

**File**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/SseTriggerTestEventResponse.kt` (NEW)

**Change**:
```kotlin
package com.thorg.serverInterface.data.response

import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class SseTriggerTestEventResponse(
    /** The event ID that was generated for the triggered event. */
    val eventId: String,
    /** Echo of the payload that was sent. */
    val payload: String,
)
```

**Acceptance Criteria**: Both have `@Serdeable` annotation.

#### Step 1.5: Create the trigger controller

**File**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/dev/DevControllerSseTriggerTestEvent.kt` (NEW)

**Change**:
```kotlin
package com.thorg.server.controller.dev

import com.asgard.core.out.OutFactory
import com.thorg.core.shared.sse.SseIntegTestEvent
import com.thorg.server.context.withRequestContext
import com.thorg.server.sse.SseEventBroadcaster
import com.thorg.server.sse.SseEventIdFactory
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.SseTriggerTestEventRequest
import com.thorg.serverInterface.data.response.SseTriggerTestEventResponse
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post

/**
 * Dev endpoint to trigger a test SSE event.
 *
 * This bypasses normal business logic and directly broadcasts an
 * SseIntegTestEvent to the specified stream. Used for integration
 * testing of SSE event delivery.
 */
@Controller(ThorgServerConstants.UrlPath.Dev.SseTriggerTestEvent.PATH)
class DevControllerSseTriggerTestEvent(
    private val broadcaster: SseEventBroadcaster,
    private val eventIdFactory: SseEventIdFactory,
    outFactory: OutFactory,
) {
    private val out = outFactory.getOutForClass(DevControllerSseTriggerTestEvent::class)

    @Post
    suspend fun triggerTestEvent(
        @Body request: SseTriggerTestEventRequest,
    ): HttpResponse<SseTriggerTestEventResponse> = withRequestContext(out) {
        val eventId = eventIdFactory.nextId(request.streamId)  // CORRECTED: uses nextId with streamId

        val event = SseIntegTestEvent(
            eventId = eventId,
            timestampEventCreatedMillis = System.currentTimeMillis(),
            payload = request.payload,
        )

        broadcaster.broadcast(request.streamId, event)

        HttpResponse.ok(
            SseTriggerTestEventResponse(
                eventId = eventId.value,
                payload = request.payload,
            )
        )
    }
}
```

**Acceptance Criteria**:
- Uses dependency injection for broadcaster, eventIdFactory, outFactory
- Uses `withRequestContext` wrapper
- Uses `eventIdFactory.nextId(request.streamId)` (NOT `.create()`)
- Returns response with event details

#### Step 1.6: Add Kotlin unit test for the event

**File**: `/source/libraries/kotlin-mp/thorgCoreShared/src/commonTest/kotlin/com/thorg/core/shared/sse/SseIntegTestEvent__Serialization__Test.kt` (NEW)

**Change**: Add serialization test following pattern of `NoteInFocusSseEventTest.kt`. Use naming pattern `SseIntegTestEvent__Serialization__Test`.

**Acceptance Criteria**: Verify serialization/deserialization works correctly.

#### Phase 1 Verification
1. Run `./gradlew buildLibs` - should compile without errors
2. Run `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.shared.sse.SseIntegTestEvent__Serialization__Test"` - should pass

**Dependencies**: None (this is the first phase)

---

### Phase 2: Client-Side (TypeScript)

**Goal**: Wire up the new event type on the TypeScript client and update the integration test.

**Components Affected**:
- `thorg-core-shared-ts` - event types and wiring
- `thorg-core-ts` - integration test

#### Step 2.1: Add event type constant

**File**: `/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`

**Change**: Add to `SseEventTypeValues`:
```typescript
export const SseEventTypeValues = {
  NOTE_IN_FOCUS: 'noteInFocus',
  ERROR: 'error',
  CONNECTED: 'connected',
  SSE_INTEG_TEST_EVENT: 'sseIntegTestEvent',  // ADD THIS
} as const;
```

**Acceptance Criteria**: Value matches Kotlin constant exactly.

#### Step 2.2: Add TypeScript type for the event and update SseEventHandlers

**File**: `/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`

**Change**: Add type alias and update `SseEventHandlers` to make ALL handlers optional:
```typescript
// Add interface for the test event
interface SseIntegTestEvent {
  readonly eventId: { value: string };
  readonly timestampEventCreatedMillis: number;
  readonly eventType: string;
  readonly payload: string;
}

// Update SseEventHandlers - make ALL handlers optional
export type SseEventHandlers = {
  [SseEventTypeValues.NOTE_IN_FOCUS]?: (event: NoteInFocusSseEvent) => void;
  [SseEventTypeValues.SSE_INTEG_TEST_EVENT]?: (event: SseIntegTestEvent) => void;
  // Handlers are optional since not all consumers need all event types
};
```

**Note**: Making handlers optional requires updating ALL handler invocations in `sseEventWiring.ts` to use optional chaining.

**Acceptance Criteria**: Type-safe handler signature defined, all handlers optional.

#### Step 2.3: Update sseEventWiring.ts - ALL handler calls use optional chaining

**File**: `/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`

**Change 1**: Update EXISTING `NOTE_IN_FOCUS` handler call to use optional chaining (line 76):
```typescript
// BEFORE:
handlers[SseEventTypeValues.NOTE_IN_FOCUS](event);

// AFTER:
handlers[SseEventTypeValues.NOTE_IN_FOCUS]?.(event);
```

**Change 2**: Add listener for the new event type with optional chaining:
```typescript
// After existing noteInFocus listener
eventSource.addEventListener(SseEventTypeValues.SSE_INTEG_TEST_EVENT, (msg: MessageEvent) => {
  out.debugNoWaiting(
    'Received sseIntegTestEvent event',
    new Val(SseEventTypeValues.SSE_INTEG_TEST_EVENT, ValType.SSE_EVENT_TYPE),
    new Val(msg.data, ValType.SSE_EVENT_DATA)
  );
  try {
    const event = JSON.parse(msg.data) as SseIntegTestEvent;
    handlers[SseEventTypeValues.SSE_INTEG_TEST_EVENT]?.(event);  // OPTIONAL CHAINING
  } catch (parseError) {
    out.errorNoWaiting('Failed to parse sseIntegTestEvent event', new ValError(parseError));
  }
});
```

**Acceptance Criteria**:
- ALL handler calls use optional chaining (`?.`)
- New event listener added following existing pattern

#### Step 2.4: Update exports in index.ts

**File**: `/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/index.ts`

**Change**: Export the new type:
```typescript
export {
  ThorgSSEClient,
  SseEventHandlers,
  SseConnection,
  SseConnectionOptions,
  SseEventTypeValues,
  SseEventType,
  NoteInFocusSseEvent,
  SseIntegTestEvent,  // ADD THIS
} from './ThorgSSEClient';
```

#### Step 2.5: Update SseEventTypeValues.test.ts

**File**: `/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/SseEventTypeValues.test.ts`

**Change**: Add test for new constant:
```typescript
it('THEN SSE_INTEG_TEST_EVENT matches', () => {
  expect(SseEventTypeValues.SSE_INTEG_TEST_EVENT).toBe(KotlinSseEventTypes.SSE_INTEG_TEST_EVENT);
});
```

**Acceptance Criteria**: Test verifies TS and Kotlin values match.

#### Step 2.6: Update integration test

**File**: `/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.integtest.ts`

**Change**: Rewrite test to use new trigger endpoint (using fetch directly - simpler than adding client method):

```typescript
describe('GIVEN SSE connection via ThorgSSEClientImpl', () => {
  it('WHEN triggering a test event THEN SSE event is received with correct payload', async () => {
    // GIVEN: Create SSE client and connect
    const baseUrl = `http://localhost:${client.port}` as ServerBaseUrl;
    const sseClient = new ThorgSSEClientImpl(baseUrl, IntegFactory.outFactory);
    const receivedEvents: SseIntegTestEvent[] = [];
    let subscriptionReady = false;
    const testPayload = `test-payload-${Date.now()}`;

    const connection = sseClient.connectToMainWebviewStream(
      {
        [SseEventTypeValues.SSE_INTEG_TEST_EVENT]: (event: SseIntegTestEvent) => {
          receivedEvents.push(event);
        },
      },
      {
        onConnected: () => {
          subscriptionReady = true;
        },
      }
    );

    try {
      // Wait for subscription to be ready
      await waitForCondition(() => subscriptionReady, { checkIntervalMs: 50, timeoutMs: 10000 });

      // WHEN: Trigger test event via HTTP endpoint (using fetch directly)
      const triggerResponse = await fetch(`${baseUrl}/dev/sse-trigger-test-event`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          streamId: 'ThorgMainWebview',
          payload: testPayload,
        }),
      });
      expect(triggerResponse.ok).toBe(true);

      // THEN: Wait for SSE event with matching payload
      await waitForCondition(
        () => receivedEvents.some((e) => e.payload === testPayload),
        { checkIntervalMs: 50, timeoutMs: 10000 }
      );

      const receivedEvent = receivedEvents.find((e) => e.payload === testPayload);
      expect(receivedEvent).toBeDefined();
      expect(receivedEvent!.payload).toBe(testPayload);
      expect(receivedEvent!.eventType).toBe(SseEventTypeValues.SSE_INTEG_TEST_EVENT);
    } finally {
      connection.close();
    }
  }, 20_000);
});
```

**Acceptance Criteria**:
- Test uses unique payload to avoid interference
- Waits for subscription ready before triggering
- Uses polling for event reception (no blind delays)
- Verifies exact payload roundtrip
- Uses fetch directly (no DevThorgServerClient method needed)

#### Phase 2 Verification
1. Run `npm run compile` from thorg-vscode directory - should compile
2. Run `npm run test:core` or specific test file - should pass
3. Run integration test with server running

**Dependencies**: Phase 1 must be complete (server must have the endpoint)

---

## Technical Considerations

### Why Test-Only Event Rather Than Using Existing Events?

1. **Isolation**: No dependency on note focusing logic, file system state, or kernel behavior
2. **Determinism**: Test controls exact payload, can use unique identifiers per test run
3. **Speed**: No need to set up notes, trigger focus, wait for processing
4. **Clarity**: Test failure points directly to SSE delivery, not business logic

### Event Naming Convention

Using `sseIntegTestEvent` (camelCase) follows the existing pattern (`noteInFocus`, `connected`, `error`).

### Should This Be Production Code?

Yes, for several reasons:
1. `/dev` endpoints are already for non-production use
2. Conditional compilation adds complexity
3. The event itself is harmless if triggered in production
4. Useful for debugging SSE issues in any environment

### Handler Optionality

Changed `SseEventHandlers` to have optional handlers (`?`) because:
1. Not all consumers care about all event types
2. Test code only registers for the test event
3. Existing code doesn't need to change if it doesn't use new event

**IMPORTANT**: When handlers are optional, ALL handler invocations MUST use optional chaining (`?.`). This includes updating the existing `NOTE_IN_FOCUS` handler call.

### Error Handling

The controller should:
1. Return 200 with event details on success
2. Let standard error handling catch invalid requests
3. Log the trigger action for debugging

---

## Testing Strategy

### Unit Tests (Phase 1)

1. **SseIntegTestEvent__Serialization__Test** (Kotlin)
   - Serialization roundtrip
   - eventType defaults correctly

### Integration Tests (Phase 2)

1. **SseEventTypeValues.test.ts** (TypeScript)
   - New constant matches Kotlin value

2. **ThorgSSEClient.eventDelivery.integtest.ts** (TypeScript)
   - Full roundtrip: HTTP trigger -> SSE delivery -> client receipt
   - Payload integrity verification

### Edge Cases to Consider

1. Multiple events triggered in quick succession
2. Connection closed before event received
3. Invalid streamId in trigger request (should error)
4. Empty payload (should work - valid use case)

---

## Open Questions / Decisions Needed

### Already Decided (from exploration)
1. **Endpoint location**: `/dev/sse-trigger-test-event` (under dev path)
2. **Event naming**: `sseIntegTestEvent` (camelCase like others)
3. **No conditional compilation**: Test endpoint acceptable in dev path

### No Outstanding Questions
The requirements are clear and the implementation path is straightforward.

---

## File Summary

### Phase 1 - Server (Kotlin)

| File | Action |
|------|--------|
| `thorgCoreShared/.../sse/SseEventTypes.kt` | Modify - add constant |
| `thorgCoreShared/.../sse/SseIntegTestEvent.kt` | Create |
| `thorgServer/.../serverInterface/ThorgServerConstants.kt` | Modify - add path |
| `thorgServer/.../data/request/SseTriggerTestEventRequest.kt` | Create |
| `thorgServer/.../data/response/SseTriggerTestEventResponse.kt` | Create |
| `thorgServer/.../controller/dev/DevControllerSseTriggerTestEvent.kt` | Create |
| `thorgCoreShared/.../sse/SseIntegTestEvent__Serialization__Test.kt` | Create |

### Phase 2 - Client (TypeScript)

| File | Action |
|------|--------|
| `thorg-core-shared-ts/.../thorgClient/ThorgSSEClient.ts` | Modify - add constant + type + make handlers optional |
| `thorg-core-shared-ts/.../thorgClient/sse/sseEventWiring.ts` | Modify - add listener + update existing handler to use `?.` |
| `thorg-core-shared-ts/.../thorgClient/index.ts` | Modify - add export |
| `thorg-core-shared-ts/.../thorgClient/SseEventTypeValues.test.ts` | Modify - add test |
| `thorg-core-ts/.../thorgClient/ThorgSSEClient.eventDelivery.integtest.ts` | Modify - rewrite test |

---

## REVISION COMPLETE

All reviewer feedback has been addressed:

1. **MUST FIX (1):** `eventIdFactory.create()` changed to `eventIdFactory.nextId(request.streamId)` in Step 1.5
2. **MUST FIX (2):** Step 2.3 updated to use optional chaining on ALL handler calls, including existing `NOTE_IN_FOCUS` handler
3. **Optional (1) - ACCEPTED:** Step 2.6 (DevThorgServerClient method) removed - using fetch directly in test
4. **Optional (2) - ACCEPTED:** Test class naming follows `SseIntegTestEvent__XXX__Test` pattern

**Plan is ready for implementation.**
