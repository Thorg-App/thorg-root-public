# Implementor Feedback - SSE Integration Test Refactoring

## Summary

Addressed user feedback to improve SSE integration test access patterns.

## Changes Made

### Feedback 1: ThorgServerClient provides ThorgSSEClient

**Files Modified:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
  - Added `ThorgSSEClient` import
  - Added `sseClient: ThorgSSEClient` property to interface

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`
  - Added imports for `ThorgSSEClient` and `ThorgSSEClientImpl`
  - Added `sseClient: ThorgSSEClient` property to `ThorgServerClientL1Impl`
  - Created `ThorgSSEClientImpl` instance in constructor, reusing `baseUrl` and `outFactory`

**Usage Change:**
```typescript
// Before:
const baseUrl = `http://localhost:${client.port}` as ServerBaseUrl;
const sseClient = new ThorgSSEClientImpl(baseUrl, IntegFactory.outFactory);

// After:
const sseClient = client.sseClient;
```

### Feedback 2: DevThorgServerClient provides triggerTestEvent

**Files Created:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/data/SseTriggerTestEventRequest.ts`
  - Defines `SseStreamId` type and `SseTriggerTestEventRequest` interface

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/data/SseTriggerTestEventResponse.ts`
  - Defines `SseTriggerTestEventResponse` interface

**Files Modified:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/data/index.ts`
  - Added exports for new request/response types

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/DevThorgServerClient.ts`
  - Added import for request/response types
  - Added `triggerTestEvent` method to interface

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/impl/DevThorgServerClientImpl.ts`
  - Added import for request/response types
  - Implemented `triggerTestEvent` method using `l0Client.postCallWithRequest`

**Usage Change:**
```typescript
// Before:
const triggerResponse = await fetch(`${baseUrl}/dev/sse-trigger-test-event`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ streamId: 'ThorgMainWebview', payload: testPayload }),
});

// After:
const triggerResponse = await client.devClient.triggerTestEvent({
  streamId: 'ThorgMainWebview',
  payload: testPayload,
});
```

### Test File Updated
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.integtest.ts`
  - Updated imports (removed `ThorgSSEClientImpl`, `ServerBaseUrl`)
  - Uses `client.sseClient` instead of creating new instance
  - Uses `client.devClient.triggerTestEvent()` instead of raw `fetch`

### Test Mock Updated
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts`
  - Added `triggerTestEvent` to mock devClient
  - Added mock sseClient with required properties

## Design Decisions

1. **SseStreamId as TypeScript type**: Used `type SseStreamId = 'ThorgMainWebview'` to match Kotlin enum. This provides type safety for the request while keeping the API simple.

2. **SSE client created in L1 constructor**: The SSE client is created lazily in `ThorgServerClientL1Impl` constructor, reusing the same `baseUrl` and `outFactory` parameters. This ensures consistency across all clients.

3. **Follows existing patterns**: The `triggerTestEvent` method follows the same pattern as `benchmarkTurnaround` in `DevThorgServerClient`, using the L0 client for HTTP operations.
