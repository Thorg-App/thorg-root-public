# Implementation Plan: Client Infrastructure for Markdown Editor Sync

## 1. Problem Understanding

### Goal
Prepare the TypeScript client infrastructure to:
1. Call server API endpoints for markdown editor changes (both native and webview sources)
2. Register to receive SSE updates for markdown content changes
3. No view wiring - only client infrastructure layer

### Key Constraints
- API request/response objects MUST come from Kotlin (`@thorg/kotlin-core-shared`)
- Follow existing patterns exactly (sub-client pattern, SSE event wiring)
- Must support both extension host (native editor) and webview (WYSIWYG) as change sources
- EXT_HOST SSE stream path needs to be added

### Existing Patterns (Summary)
| Pattern | Example | Location |
|---------|---------|----------|
| Sub-client interface | `VaultThorgServerClient` | `thorg-core-shared-ts/src/core/thorgClient/VaultThorgServerClient.ts` |
| Sub-client impl | `VaultThorgServerClientImpl` | `impl/VaultThorgServerClientImpl.ts` |
| SSE event types | `SseEventTypeValues` | `ThorgSSEClient.ts` |
| SSE event handlers | `SseEventHandlers` | `ThorgSSEClient.ts` |
| SSE event wiring | `registerSseEvent<TEvent>()` | `sse/sseEventWiring.ts` |
| SSE stream paths | `SSE_STREAM_PATHS` | `impl/ThorgSSEClientImpl.ts` |

---

## 2. High-Level Architecture

### Component Diagram

```
                    ThorgServerClient
                           |
    +----------------------+----------------------+
    |                      |                      |
vaultClient           devClient          markdownEditorClient (NEW)
    |                      |                      |
VaultThorgServerClientImpl DevThorgServerClientImpl  MarkdownEditorThorgServerClientImpl (NEW)


                    ThorgSSEClient
                           |
            +-------------+--------------+
            |                            |
    connectToMainWebviewStream    connectToExtHostStream (NEW)
            |                            |
    SseEventHandlers with         SseEventHandlers with
    MARKDOWN_CONTENT_CHANGED      MARKDOWN_CONTENT_CHANGED (NEW)
```

### Data Flow

```
[Native Editor Change]
        |
        v
MarkdownEditorThorgServerClient.sendChangeFromNative(change)
        |
        v
POST /vsc/api/per-view/markdown-editor/change-from-native
        |
        v
Server processes, broadcasts SSE to MAIN_WEBVIEW stream
        |
        v
Webview receives MARKDOWN_CONTENT_CHANGED event

[Webview WYSIWYG Change]
        |
        v
MarkdownEditorThorgServerClient.sendChangeFromWebview(change)
        |
        v
POST /vsc/api/per-view/markdown-editor/change-from-webview
        |
        v
Server processes, broadcasts SSE to EXT_HOST stream
        |
        v
Extension host receives MARKDOWN_CONTENT_CHANGED event
```

---

## 3. Implementation Phases

### Phase 1: Add SSE Event Type for Markdown Content Changed

**Goal:** Enable TypeScript to handle `MARKDOWN_CONTENT_CHANGED` SSE events with proper type safety.

**Components Affected:**
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/SseEventTypeValues.test.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/index.ts`

**Key Steps:**

1. **Add `MARKDOWN_CONTENT_CHANGED` to `SseEventTypeValues`** in `ThorgSSEClient.ts`:
   ```typescript
   export const SseEventTypeValues = {
     NOTE_IN_FOCUS: 'noteInFocus',
     ERROR: 'error',
     CONNECTED: 'connected',
     SSE_INTEG_TEST_EVENT: 'sseIntegTestEvent',
     MARKDOWN_CONTENT_CHANGED: 'markdownContentChanged', // NEW
   } as const;
   ```

2. **Create type alias for Kotlin event** in `ThorgSSEClient.ts`:
   ```typescript
   type MarkdownContentChangedSseEvent = com.thorg.core.shared.sse.MarkdownContentChangedSseEvent;
   ```

3. **Add handler to `SseEventHandlers`** type:
   ```typescript
   export type SseEventHandlers = {
     [SseEventTypeValues.NOTE_IN_FOCUS]?: (event: NoteInFocusSseEvent) => void;
     [SseEventTypeValues.SSE_INTEG_TEST_EVENT]?: (event: SseIntegTestEvent) => void;
     [SseEventTypeValues.MARKDOWN_CONTENT_CHANGED]?: (event: MarkdownContentChangedSseEvent) => void; // NEW
   };
   ```

4. **Export the type** from `index.ts`:
   ```typescript
   export {
     // ... existing exports
     MarkdownContentChangedSseEvent, // NEW
   } from './ThorgSSEClient';
   ```

5. **Add test case** in `SseEventTypeValues.test.ts`:
   ```typescript
   it('THEN MARKDOWN_CONTENT_CHANGED matches', () => {
     expect(SseEventTypeValues.MARKDOWN_CONTENT_CHANGED).toBe(KotlinSseEventTypes.MARKDOWN_CONTENT_CHANGED);
   });
   ```

**Verification:**
- `npm run test:core` passes (unit test validates sync with Kotlin)
- TypeScript compiles without errors

---

### Phase 2: Register SSE Event Listener in Event Wiring

**Goal:** Wire up the `MARKDOWN_CONTENT_CHANGED` event listener in the SSE connection logic.

**Components Affected:**
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`

**Key Steps:**

1. **Import the new event type** at the top of `sseEventWiring.ts`:
   ```typescript
   import {
     // ... existing imports
     MarkdownContentChangedSseEvent, // NEW
   } from '../ThorgSSEClient';
   ```

2. **Register the event listener** in `createSseConnection()` function (after the existing `registerSseEvent` calls):
   ```typescript
   registerSseEvent<MarkdownContentChangedSseEvent>(eventSource, out, {
     eventType: SseEventTypeValues.MARKDOWN_CONTENT_CHANGED,
     eventDescription: 'Received markdownContentChanged event',
     logLevel: 'debug',
     onEvent: (event) => handlers[SseEventTypeValues.MARKDOWN_CONTENT_CHANGED]?.(event),
   });
   ```

**Dependencies:** Phase 1

**Verification:**
- TypeScript compiles without errors
- Existing SSE tests continue to pass

---

### Phase 3: Add EXT_HOST SSE Stream Path

**Goal:** Add the extension host SSE stream path for receiving server-to-exthost events.

**Components Affected:**
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/SseTriggerTestEventRequest.ts`

**Key Steps:**

1. **Add `EXT_HOST` to `SSE_STREAM_PATHS`** in `ThorgSSEClientImpl.ts`:
   ```typescript
   export const SSE_STREAM_PATHS = {
     MAIN_WEBVIEW: '/vsc/sse/per-view/thorg-main-webview',
     EXT_HOST: '/vsc/sse/per-view/thorg-ext-host', // NEW
   } as const;
   ```

2. **Update `SseStreamPath` type** (if exists) to include new value

3. **Add convenience method** to `ThorgSSEClient` interface:
   ```typescript
   /**
    * Connect to the extension host SSE stream.
    * Used for receiving server-initiated events in the VSCode extension host.
    *
    * @param handlers - Event handlers for each SSE event type
    * @param options - Optional connection lifecycle callbacks
    * @returns Connection handle for closing the connection
    */
   connectToExtHostStream(handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection;
   ```

4. **Implement the method** in `ThorgSSEClientImpl`:
   ```typescript
   connectToExtHostStream(handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection {
     return this.connectToStream(SSE_STREAM_PATHS.EXT_HOST, handlers, options);
   }
   ```

5. **Update `SseStreamId` type** in `SseTriggerTestEventRequest.ts`:
   ```typescript
   export type SseStreamId = 'ThorgMainWebview' | 'ThorgExtHost';
   ```

**Dependencies:** Phase 2

**Verification:**
- TypeScript compiles without errors
- `SSE_STREAM_PATHS.EXT_HOST` is accessible

---

### Phase 4: Create Markdown Editor Sub-Client Interface

**Goal:** Define the interface for markdown editor API operations.

**Components Affected:**
- NEW: `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/index.ts`

**Key Steps:**

1. **Create interface file** `MarkdownEditorThorgServerClient.ts`:
   ```typescript
   import { com } from '@thorg/kotlin-core-shared';

   type MarkdownEditorChange = com.thorg.core.shared.vsc.MarkdownEditorChange;
   type MarkdownEditorChangeApiResponse = com.thorg.core.shared.vsc.MarkdownEditorChangeApiResponse;

   /**
    * Client interface for markdown editor synchronization operations.
    *
    * Handles bidirectional sync between native VSCode editor and WYSIWYG webview.
    * The server acts as the single source of truth for markdown content.
    *
    * Access via {@link ThorgServerClient.markdownEditorClient}.
    */
   export interface MarkdownEditorThorgServerClient {
     /**
      * Send a markdown change originating from the native VSCode text editor.
      *
      * The server will process the change and broadcast an SSE event to the
      * MAIN_WEBVIEW stream so the webview can update its WYSIWYG representation.
      *
      * @param change - The markdown change with file path, content, and timestamp
      * @returns Response indicating processing status (PROCESSED, DROPPED_AS_ECHO, VALIDATION_ERROR)
      */
     sendChangeFromNative(change: MarkdownEditorChange): Promise<MarkdownEditorChangeApiResponse>;

     /**
      * Send a markdown change originating from the webview WYSIWYG editor.
      *
      * The server will process the change and broadcast an SSE event to the
      * EXT_HOST stream so the extension can update the native text document.
      *
      * @param change - The markdown change with file path, content, and timestamp
      * @returns Response indicating processing status (PROCESSED, DROPPED_AS_ECHO, VALIDATION_ERROR)
      */
     sendChangeFromWebview(change: MarkdownEditorChange): Promise<MarkdownEditorChangeApiResponse>;
   }

   // Re-export Kotlin types for consumers
   export type { MarkdownEditorChange, MarkdownEditorChangeApiResponse };
   ```

2. **Export from `index.ts`**:
   ```typescript
   export { MarkdownEditorThorgServerClient, MarkdownEditorChange, MarkdownEditorChangeApiResponse } from './MarkdownEditorThorgServerClient';
   ```

**Dependencies:** None (can run in parallel with Phases 1-3)

**Verification:**
- TypeScript compiles without errors
- Interface is importable from `@thorg/core-shared`

---

### Phase 5: Implement Markdown Editor Sub-Client

**Goal:** Implement the markdown editor client with HTTP calls.

**Components Affected:**
- NEW: `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/index.ts`

**Key Steps:**

1. **Create implementation file** `MarkdownEditorThorgServerClientImpl.ts`:
   ```typescript
   import { com } from '@thorg/kotlin-core-shared';
   import { MarkdownEditorThorgServerClient, MarkdownEditorChange, MarkdownEditorChangeApiResponse } from '../MarkdownEditorThorgServerClient';
   import { ThorgServerClientL0 } from './ThorgServerClientImpl';

   /** Implementation of markdown editor synchronization client. */
   export class MarkdownEditorThorgServerClientImpl implements MarkdownEditorThorgServerClient {
     constructor(private readonly l0Client: ThorgServerClientL0) {}

     async sendChangeFromNative(change: MarkdownEditorChange): Promise<MarkdownEditorChangeApiResponse> {
       return await this.l0Client.postCallWithRequest<MarkdownEditorChangeApiResponse>(
         'vsc/api/per-view/markdown-editor/change-from-native',
         change
       );
     }

     async sendChangeFromWebview(change: MarkdownEditorChange): Promise<MarkdownEditorChangeApiResponse> {
       return await this.l0Client.postCallWithRequest<MarkdownEditorChangeApiResponse>(
         'vsc/api/per-view/markdown-editor/change-from-webview',
         change
       );
     }
   }
   ```

2. **Export from `impl/index.ts`**:
   ```typescript
   export { MarkdownEditorThorgServerClientImpl } from './MarkdownEditorThorgServerClientImpl';
   ```

**Dependencies:** Phase 4

**Verification:**
- TypeScript compiles without errors
- Implementation class is importable

---

### Phase 6: Wire Sub-Client into ThorgServerClient

**Goal:** Add `markdownEditorClient` property to `ThorgServerClient` interface and implementation.

**Components Affected:**
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`

**Key Steps:**

1. **Add import** to `ThorgServerClient.ts`:
   ```typescript
   import { MarkdownEditorThorgServerClient } from './MarkdownEditorThorgServerClient';
   ```

2. **Add property** to `ThorgServerClient` interface:
   ```typescript
   export interface ThorgServerClient extends ThorgLightClient {
     // ... existing properties

     /** Markdown editor synchronization operations. */
     readonly markdownEditorClient: MarkdownEditorThorgServerClient;

     // ... existing methods
   }
   ```

3. **Add import** to `ThorgServerClientImpl.ts`:
   ```typescript
   import { MarkdownEditorThorgServerClient } from '../MarkdownEditorThorgServerClient';
   import { MarkdownEditorThorgServerClientImpl } from './MarkdownEditorThorgServerClientImpl';
   ```

4. **Add property and initialization** to `ThorgServerClientL1Impl`:
   ```typescript
   export class ThorgServerClientL1Impl implements ThorgServerClient {
     // ... existing properties
     public readonly markdownEditorClient: MarkdownEditorThorgServerClient;

     constructor(l0Client: ThorgServerClientL0, outFactory: OutFactory) {
       // ... existing initialization
       this.markdownEditorClient = new MarkdownEditorThorgServerClientImpl(l0Client);
     }
     // ... existing methods
   }
   ```

**Dependencies:** Phase 5

**Verification:**
- TypeScript compiles without errors
- `client.markdownEditorClient` is accessible from any `ThorgServerClient` instance

---

## 4. Technical Considerations

### API Endpoint Paths
The endpoints are `vsc/api/per-view/markdown-editor/...` which differs from most existing endpoints that use shorter paths like `vault/register`. This is intentional as the API guide specifies these full paths.

### Kotlin Type Usage
All request/response types come from `@thorg/kotlin-core-shared`:
- `com.thorg.core.shared.vsc.MarkdownEditorChange`
- `com.thorg.core.shared.vsc.MarkdownEditorChangeApiResponse`
- `com.thorg.core.shared.vsc.MarkdownEditorChangeStatus`
- `com.thorg.core.shared.sse.MarkdownContentChangedSseEvent`

TypeScript type aliases are created for cleaner usage.

### Error Handling
- HTTP errors follow existing `postCallWithRequest` pattern (throws on non-200 status)
- The response includes a `status` enum that the caller should check:
  - `PROCESSED` - Change was accepted and applied
  - `DROPPED_AS_ECHO` - Change was an echo of what server already has (normal in sync scenarios)
  - `VALIDATION_ERROR` - Change failed validation

### Long/BigInt Handling
Kotlin `Long` types (like `timestampMillis`) are typed as `any/* kotlin.Long */` in the `.d.ts` file. JavaScript/TypeScript will receive these as `number` or `bigint` depending on the value. The existing patterns handle this implicitly.

---

## 5. Testing Strategy

### Unit Tests

**File:** `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/SseEventTypeValues.test.ts`

| Test Case | What to Verify |
|-----------|----------------|
| MARKDOWN_CONTENT_CHANGED matches Kotlin | TypeScript literal equals `KotlinSseEventTypes.MARKDOWN_CONTENT_CHANGED` |

### Integration Tests

**File:** `thorg-core-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.integtest.ts` (NEW)

| Test Case | What to Verify |
|-----------|----------------|
| sendChangeFromNative returns response | API call succeeds, returns `MarkdownEditorChangeApiResponse` with valid status |
| sendChangeFromWebview returns response | API call succeeds, returns `MarkdownEditorChangeApiResponse` with valid status |
| sendChangeFromNative with invalid path returns VALIDATION_ERROR | Error case handling works |

**File:** `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.markdownContentChanged.integtest.ts` (NEW)

| Test Case | What to Verify |
|-----------|----------------|
| MARKDOWN_CONTENT_CHANGED event received on MAIN_WEBVIEW stream | After calling `sendChangeFromNative`, webview stream receives event |
| MARKDOWN_CONTENT_CHANGED event received on EXT_HOST stream | After calling `sendChangeFromWebview`, ext host stream receives event |

**Note:** Integration tests require the server to have the corresponding endpoints implemented. If the server does not yet support these endpoints, the tests should be marked as skipped with a clear TODO comment.

### Key Test Scenarios

1. **Happy path - Native to Webview:**
   - Connect to MAIN_WEBVIEW SSE stream
   - Call `sendChangeFromNative()`
   - Verify SSE event received with matching content

2. **Happy path - Webview to Native:**
   - Connect to EXT_HOST SSE stream
   - Call `sendChangeFromWebview()`
   - Verify SSE event received with matching content

3. **Echo detection:**
   - Send same change twice in quick succession
   - Second call should return `DROPPED_AS_ECHO` status

---

## 6. File Summary

### Files to Create

| File | Purpose |
|------|---------|
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts` | Interface for markdown editor client |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts` | Implementation of markdown editor client |
| `thorg-core-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.integtest.ts` | Integration tests for API calls |
| `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.markdownContentChanged.integtest.ts` | Integration tests for SSE events |

### Files to Modify

| File | Changes |
|------|---------|
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts` | Add `MARKDOWN_CONTENT_CHANGED` to `SseEventTypeValues`, add type alias, update `SseEventHandlers` |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts` | Register event listener for `MARKDOWN_CONTENT_CHANGED` |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts` | Add `EXT_HOST` to `SSE_STREAM_PATHS`, add `connectToExtHostStream()` |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` | Add `markdownEditorClient` property |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts` | Instantiate `MarkdownEditorThorgServerClientImpl` |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/index.ts` | Export new types |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/index.ts` | Export new impl |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/SseEventTypeValues.test.ts` | Add test for `MARKDOWN_CONTENT_CHANGED` |
| `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/SseTriggerTestEventRequest.ts` | Update `SseStreamId` type |

---

## 7. Open Questions / Decisions Needed

1. **Server readiness:** Are the Kotlin endpoints (`/vsc/api/per-view/markdown-editor/change-from-native` and `/vsc/api/per-view/markdown-editor/change-from-webview`) already implemented? If not, integration tests should be skipped.

2. **SSE stream for EXT_HOST:** Is the Kotlin server already configured to broadcast to the `ThorgExtHost` stream? The `SseStreamId` enum in Kotlin shows `ThorgExtHost` exists, but need to confirm the endpoint path.

3. **Frontmatter JSON handling:** The `MarkdownEditorChange.frontmatterJson` is nullable. Should we document any specific expectations for the client callers?

---

## 8. Acceptance Criteria

- [ ] `./compile.sh` passes with no TypeScript errors
- [ ] `npm run test:core` passes (unit tests including new SSE type test)
- [ ] `SseEventTypeValues.MARKDOWN_CONTENT_CHANGED` is defined and exported
- [ ] `MarkdownContentChangedSseEvent` type is exported from `@thorg/core-shared`
- [ ] `SSE_STREAM_PATHS.EXT_HOST` is defined
- [ ] `ThorgSSEClient.connectToExtHostStream()` method exists
- [ ] `ThorgServerClient.markdownEditorClient` property exists
- [ ] `MarkdownEditorThorgServerClient.sendChangeFromNative()` method exists
- [ ] `MarkdownEditorThorgServerClient.sendChangeFromWebview()` method exists
- [ ] All Kotlin types used come from `@thorg/kotlin-core-shared` (no TS re-definitions of data structures)
