# PLANNER Private State: SSE Integration Test Event

## Iteration History

### Iteration 1
- Created initial plan based on codebase exploration
- Identified all files to modify/create
- Followed existing patterns for SSE events and dev controllers

### Iteration 2 (Current)
- Received reviewer feedback: "APPROVED WITH MINOR REVISIONS"
- Addressed all required changes:
  1. Fixed `SseEventIdFactory` method name: `create()` -> `nextId(request.streamId)`
  2. Ensured ALL handler calls use optional chaining when handlers are optional
- Accepted optional improvements:
  1. Removed Step 2.6 (DevThorgServerClient method) - simpler to use fetch directly
  2. Using `SseIntegTestEvent__XXX__Test` naming pattern for Kotlin tests

## Key Implementation Details

### SseEventIdFactory Usage
The `SseEventIdFactory.nextId(streamId)` method is the correct API. It:
- Requires a `SseStreamId` parameter
- Generates stream-specific sequential IDs
- Uses server start time + stream name + sequence number

### Handler Optionality
When making `SseEventHandlers` handlers optional (`?`):
- ALL handler invocations must use optional chaining (`?.`)
- This includes the existing `NOTE_IN_FOCUS` handler call on line 76 of `sseEventWiring.ts`
- Prevents runtime errors when handlers are not registered

### Test Simplification
Using `fetch()` directly in the integration test instead of adding a `DevThorgServerClient` method:
- Follows 80/20 principle
- Keeps test code self-contained
- Less code to maintain
- Test-specific functionality doesn't need client abstraction

## Verification Checklist

### Phase 1 (Server - Kotlin)
- [ ] `SseEventTypes.kt` - constant added
- [ ] `SseIntegTestEvent.kt` - new file created
- [ ] `ThorgServerConstants.kt` - path constant added
- [ ] `SseTriggerTestEventRequest.kt` - new file created
- [ ] `SseTriggerTestEventResponse.kt` - new file created
- [ ] `DevControllerSseTriggerTestEvent.kt` - new file created with `nextId(request.streamId)`
- [ ] `SseIntegTestEvent__Serialization__Test.kt` - new test file created
- [ ] `./gradlew buildLibs` passes
- [ ] Serialization test passes

### Phase 2 (Client - TypeScript)
- [ ] `ThorgSSEClient.ts` - constant + type + optional handlers
- [ ] `sseEventWiring.ts` - listener added + existing handler updated to use `?.`
- [ ] `index.ts` - export added
- [ ] `SseEventTypeValues.test.ts` - test added
- [ ] `ThorgSSEClient.eventDelivery.integtest.ts` - rewritten
- [ ] `npm run compile` passes
- [ ] TypeScript tests pass
- [ ] Integration test passes with server running

## Status
**READY FOR IMPLEMENTATION**

Plan has been revised and approved. All reviewer feedback addressed.
