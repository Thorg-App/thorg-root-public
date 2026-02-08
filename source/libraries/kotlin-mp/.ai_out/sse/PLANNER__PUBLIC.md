# Phase 6: TypeScript SSE Client - Implementation Plan (v2)

## Revision Summary (v2)

**Changes from v1 based on Plan Review feedback:**

1. **B-1 RESOLVED**: Phase 6.0 simplified - SSE types ARE exported in the built d.ts. Issue was only that `kotlin-libs/` wasn't updated. Solution: run `./gradlew copyKotlinJsLibsToVsc`.

2. **MC-1 ADDRESSED**: TypeScript-side literal types for `SseEventHandlers`. Since `SseEventTypes.NOTE_IN_FOCUS` returns `string` (not a literal type), we define TypeScript-side literal constants that match the Kotlin values.

3. **MC-3 ADDRESSED**: `outFactory` prop decision - **NOT INCLUDED** for simplicity. Rationale: SSE client uses browser `EventSource` which logs to console inherently. The SSE client implementation will use `console.warn`/`console.error` directly. If structured logging is needed later, this can be added.

4. **MN-1**: Renamed test file to `ThorgSSEClient.eventDelivery.integtest.ts` to match naming pattern.

---

## 1. Problem Understanding

### Goal
Implement a type-safe TypeScript client for consuming SSE (Server-Sent Events) from the Thorg server, with integration into the webview React components.

### Key Requirements
1. **ThorgSSEClient interface** - Define contract for SSE consumption (parallel to ThorgServerClient for request/response)
2. **Type-safe event dispatch** - Use TypeScript literal types matching Kotlin/JS exported values
3. **React integration** - Context provider pattern matching existing ThorgServerClientContext
4. **ThorgViewVSC update** - Display SSE-received focus events in the UI
5. **Integration test** - Verify end-to-end SSE event delivery

### Constraints
- No Zustand (use React `useState`)
- No blind delays in tests (use polling/await mechanisms)
- Must follow existing codebase patterns
- Browser context only (no Node.js dependencies in thorg-core-shared-ts)

### Assumptions
1. Kotlin/JS build is up-to-date (Phase 5 complete)
2. SSE server endpoint `/sse/per-view/thorg-main-webview` is operational (Phase 1-5 complete)
3. `EventSource` API is available in browser/webview context

---

## 2. High-Level Architecture

```
+---------------------------------------------------------------+
|  ThorgViewVSC.tsx (thorg-presentation)                        |
|  - Receives ThorgSSEClient via props                          |
|  - Manages sseFocusState with React useState                  |
|  - Displays SSE-received focus note info                      |
+---------------------------------------------------------------+
                              |
                              v
+---------------------------------------------------------------+
|  ThorgSSEClientContext (webview/thorg/context)                |
|  - Creates ThorgSSEClientImpl from serverBaseUrl              |
|  - Exposes useThorgSSEClient() hook                           |
|  - NO outFactory (uses console directly for browser context)  |
+---------------------------------------------------------------+
                              |
                              v
+---------------------------------------------------------------+
|  ThorgSSEClient (thorg-core-shared-ts)                        |
|  - Interface: connectToMainWebviewStream(handlers)            |
|  - Returns SseConnection with close() method                  |
+---------------------------------------------------------------+
                              |
                              v
+---------------------------------------------------------------+
|  sseEventWiring (thorg-core-shared-ts/sse/)                   |
|  - createSseConnection() - EventSource wrapper                |
|  - Type-safe dispatch using TS literal types                  |
|  - Handles unknown events gracefully                          |
+---------------------------------------------------------------+
                              |
                              v
+---------------------------------------------------------------+
|  Kotlin/JS Types (ThorgKotlinMP-thorgCoreShared)              |
|  - NoteInFocusSseEvent, SseEventId, SseStreamId               |
|  - SseEventTypes (runtime values for event type strings)      |
+---------------------------------------------------------------+
```

### Data Flow
1. Extension host sends `serverBaseUrl` via postMessage
2. `InitDataProvider` captures and stores initialization data
3. `ThorgSSEClientProvider` creates `ThorgSSEClientImpl` from `serverBaseUrl`
4. `ThorgViewVSC` receives client via props, connects to SSE stream
5. Server emits `NoteInFocusSseEvent` when focus changes
6. Event dispatched to handler, React state updated, UI re-renders

---

## 3. Implementation Phases

### Phase 6.0: Prerequisites (SIMPLE)

**Goal**: Copy Kotlin/JS artifacts to VSCode extension

**Steps**:
1. Run Gradle task: `./gradlew copyKotlinJsLibsToVsc`
2. Verify `kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.d.ts` contains SSE types

**Verification**:
```bash
grep -q "com.thorg.core.shared.sse" \
  ${THORG_ROOT}/source/app/thorg-vscode/kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.d.ts
```

**Dependencies**: None

**Note**: The SSE types ARE properly exported in the build output. The issue flagged in review (B-1) was simply that the build artifacts hadn't been copied to the VSCode extension folder.

---

### Phase 6.1: ThorgSSEClient Interface

**Goal**: Define the SSE client contract with type-safe event handlers

**Files**:
- CREATE: `thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`

**Key Steps**:
1. Import Kotlin/JS types (`NoteInFocusSseEvent`)
2. Define TypeScript-side literal type constants matching Kotlin `SseEventTypes` values
3. Define `SseEventHandlers` type using literal keys
4. Define `SseConnection` interface with `close()` method
5. Define `ThorgSSEClient` interface

**Interface Contract**:
```typescript
import { com } from 'ThorgKotlinMP-thorgCoreShared';
import { ServerBaseUrl } from './ThorgServerClient';

type NoteInFocusSseEvent = com.thorg.core.shared.sse.NoteInFocusSseEvent;

// TypeScript literal types matching Kotlin SseEventTypes values
// This provides compile-time type safety for handler keys
export const SseEventTypeValues = {
  NOTE_IN_FOCUS: 'noteInFocus',
} as const;

export type SseEventType = typeof SseEventTypeValues[keyof typeof SseEventTypeValues];

export type SseEventHandlers = {
  [SseEventTypeValues.NOTE_IN_FOCUS]: (event: NoteInFocusSseEvent) => void;
  // Add handlers here as new event types are introduced
};

export interface SseConnection {
  /** Closes the SSE connection. Safe to call multiple times. */
  close(): void;
}

export interface ThorgSSEClient {
  readonly baseUrl: ServerBaseUrl;

  /**
   * Connects to the main webview SSE stream.
   * @param handlers - Event handlers keyed by event type
   * @returns Connection handle with close() method for cleanup
   */
  connectToMainWebviewStream(handlers: SseEventHandlers): SseConnection;
}
```

**Rationale for TypeScript-side literals (MC-1 resolution)**:
- Kotlin/JS exports `SseEventTypes.NOTE_IN_FOCUS` as `string`, not a literal type
- TypeScript computed property keys require literal types for type safety
- We define matching literals in TypeScript with `as const` for full type inference
- Runtime values can be verified against Kotlin values in tests

**Dependencies**: Phase 6.0

**Verification**: TypeScript compiles without errors

---

### Phase 6.2: SSE Wiring Module

**Goal**: Implement EventSource wrapper with type-safe dispatch

**Files**:
- CREATE: `thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`
- CREATE: `thorg-core-shared-ts/src/core/thorgClient/sse/index.ts`

**Key Steps**:
1. Create `createSseConnection(baseUrl, streamPath, handlers)` function
2. Parse JSON from `EventSource.onmessage`
3. Extract `eventType` field from parsed event
4. Dispatch to appropriate handler based on `eventType`
5. Log warning for unknown event types (graceful handling)
6. Return `SseConnection` that wraps `EventSource.close()`

**Error Handling**:
- EventSource auto-reconnects on error
- Log errors via `console.error` (browser context)
- Do NOT throw - let auto-reconnect handle recovery

**Dependencies**: Phase 6.1

**Verification**: Unit test with mocked EventSource

---

### Phase 6.3: ThorgSSEClientImpl

**Goal**: Implement the SSE client

**Files**:
- CREATE: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts`
- MODIFY: `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts`
- MODIFY: `thorg-core-shared-ts/src/core/thorgClient/index.ts`

**Key Steps**:
1. Define `SSE_STREAM_PATHS` constant object with endpoint paths
2. Implement `ThorgSSEClientImpl` class
3. Implement `connectToMainWebviewStream()` delegating to `createSseConnection()`
4. Export from index files

**Verification**: TypeScript compiles, exports accessible

---

### Phase 6.4: ThorgSSEClientContext Provider

**Goal**: Create React Context for SSE client

**Files**:
- CREATE: `webview/thorg/context/ThorgSSEClientContext.tsx`

**Key Steps**:
1. Create `ThorgSSEClientContextType` interface
2. Create `ThorgSSEClientContext` with `createContext()`
3. Implement `ThorgSSEClientProvider` component:
   - Use `useInitData()` hook to get `serverBaseUrl`
   - Create `ThorgSSEClientImpl` when initialization data available
   - Memoize context value
   - **NO `outFactory` prop** (uses console directly)
4. Implement `useThorgSSEClient()` hook

**Pattern**: Follow existing `ThorgServerClientContext.tsx` but without `outFactory`

**MC-3 Resolution**: Not including `outFactory` because:
- SSE client runs in browser context where `console` is the natural logging target
- EventSource errors are browser events, logged to console automatically
- Adding `outFactory` would require threading through to `createSseConnection` for minimal benefit
- If structured logging is needed later, it can be added (YAGNI)

**Dependencies**: Phase 6.3

**Verification**: Provider renders without error

---

### Phase 6.5: Webview Integration

**Goal**: Wire SSE client into webview provider tree

**Files**:
- MODIFY: `webview/thorg/index.tsx`

**Key Steps**:
1. Import `ThorgSSEClientProvider` and `useThorgSSEClient`
2. Add `useThorgSSEClient()` call in `App` component
3. Pass `thorgSSEClient` as prop to `ThorgViewVSC`
4. Add `ThorgSSEClientProvider` to provider tree (inside `ThorgServerClientProvider`)

**Provider Nesting Order** (explicit per MC-2):
```tsx
<InitDataProvider outFactory={consoleOutFactory}>
  <ThorgServerClientProvider outFactory={consoleOutFactory}>
    <ThorgSSEClientProvider>      {/* NEW - no outFactory */}
      <FocusNoteProvider outFactory={consoleOutFactory}>
        <App />
      </FocusNoteProvider>
    </ThorgSSEClientProvider>
  </ThorgServerClientProvider>
</InitDataProvider>
```

**Dependencies**: Phase 6.4

**Verification**: Webview renders, no console errors

---

### Phase 6.6: ThorgViewVSC Integration

**Goal**: Display SSE focus events in UI

**Files**:
- MODIFY: `thorg-presentation/.../ThorgViewVSC/ThorgViewVSC.types.ts`
- MODIFY: `thorg-presentation/.../ThorgViewVSC/ThorgViewVSC.tsx`

**Key Steps**:

**ThorgViewVSC.types.ts**:
1. Import `ThorgSSEClient` from `thorg-core-shared-ts`
2. Add `thorgSSEClient: ThorgSSEClient | null` to `ThorgViewVSCProps`

**ThorgViewVSC.tsx**:
1. Define `SseFocusState` interface: `{ noteId, previousNoteId, receivedAt }`
2. Add `sseFocusState` state with `useState<SseFocusState | null>(null)`
3. Add `useEffect` to connect to SSE stream when client available:
   - Call `thorgSSEClient.connectToMainWebviewStream({ ... })`
   - Update `sseFocusState` on `NoteInFocusSseEvent`
   - Return cleanup function calling `connection.close()`
4. Replace "Panel 1" placeholder (lines 196-202) with SSE focus display

**UI Display**:
```tsx
<h3>SSE Focus Events</h3>
{sseFocusState ? (
  <>
    <p><strong>Focused Note:</strong> {sseFocusState.noteId}</p>
    {sseFocusState.previousNoteId && (
      <p><strong>Previous:</strong> {sseFocusState.previousNoteId}</p>
    )}
    <p><strong>Received:</strong> {new Date(sseFocusState.receivedAt).toLocaleTimeString()}</p>
  </>
) : (
  <p>Waiting for focus events...</p>
)}
```

**Dependencies**: Phase 6.5

**Verification**: Focus events displayed in webview panel

---

### Phase 6.7: Integration Test

**Goal**: Verify end-to-end SSE event delivery

**Files**:
- CREATE: `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.integtest.ts`

**Key Steps**:
1. Use `IntegFactory` to get server client
2. Create SSE event collector using Node.js `http` module (EventSource not available)
3. Implement `parseSseBuffer()` for manual SSE parsing
4. Use `waitForCondition()` polling helper (NO blind delays)
5. Test scenario:
   - Connect to SSE stream
   - Focus note 1 via `enqueueVisitEventByNotePath()`
   - Wait for SSE event with polling
   - Focus note 2
   - Wait for second SSE event
   - Verify `previousNoteId` in second event

**Test Pattern** (MN-3 addressed - using standard describe):
```typescript
describe('ThorgSSEClient.eventDelivery.integtest', () => {
  describe('GIVEN SSE connection to main webview stream', () => {
    it('WHEN focusing different notes THEN SSE events are received', async () => {
      // Test implementation
    }, 15_000);
  });
});
```

**Dependencies**: Phase 6.3

**Verification**: Integration test passes

---

## 4. Technical Considerations

### Critical Algorithms

**SSE Event Parsing (Node.js test)**:
```typescript
function parseSseBuffer(raw: string): { events: SseEvent[], remaining: string } {
  const blocks = raw.split('\n\n');
  const remaining = blocks.pop() || '';  // Incomplete block
  const events = blocks
    .filter(block => block.includes('data:'))
    .map(block => {
      const dataLines = block.split('\n')
        .filter(line => line.startsWith('data:'))
        .map(line => line.substring(5).trim());
      return JSON.parse(dataLines.join(''));
    });
  return { events, remaining };
}
```

**Polling Wait (NO blind delays)**:
```typescript
async function waitForCondition(
  condition: () => boolean,
  opts: { checkIntervalMs: number; timeoutMs: number }
): Promise<void> {
  const start = Date.now();
  while (!condition()) {
    if (Date.now() - start > opts.timeoutMs) {
      throw new Error(`Timeout after ${opts.timeoutMs}ms`);
    }
    await new Promise(r => setTimeout(r, opts.checkIntervalMs));
  }
}
```

### Error Handling Strategy
- **Browser SSE**: EventSource auto-reconnects, log errors only
- **Unknown events**: Log warning, do NOT throw
- **Missing client**: Render "Waiting..." state, no error

### Performance Considerations
- Memoize context values to prevent re-renders
- Use single SSE connection per webview (not per component)
- Close connection on unmount (cleanup in useEffect)

---

## 5. Testing Strategy

### Unit Tests (if time permits)
- `createSseConnection()` with mocked EventSource
- Event dispatch to correct handler
- Unknown event handling

### Integration Tests (REQUIRED)
- SSE connection establishment
- Focus event delivery for multiple notes
- Correct `previousNoteId` tracking

### Manual Verification
1. Start Thorg server
2. Open webview
3. Focus different notes in VSCode editor
4. Verify "SSE Focus Events" panel updates

---

## 6. Acceptance Criteria Checklist

- [ ] Kotlin/JS artifacts copied to VSCode extension (Phase 6.0)
- [ ] `ThorgSSEClient` interface defined (Phase 6.1)
- [ ] `SseEventTypeValues` literal constants defined (Phase 6.1)
- [ ] `SseEventHandlers` type contract defined (Phase 6.1)
- [ ] `createSseConnection()` implemented (Phase 6.2)
- [ ] `ThorgSSEClientImpl` implemented (Phase 6.3)
- [ ] Exports added to index files (Phase 6.3)
- [ ] `ThorgSSEClientContext` provider created (Phase 6.4)
- [ ] Webview provider tree updated (Phase 6.5)
- [ ] `ThorgViewVSC` types updated (Phase 6.6)
- [ ] `ThorgViewVSC` displays SSE events (Phase 6.6)
- [ ] Integration test passes (Phase 6.7)
- [ ] No Zustand dependency
- [ ] No blind delays in tests

---

## 7. Open Questions / Decisions

### Resolved
1. **Zustand?** - No, use React useState per task doc
2. **Stale stream detection?** - Deferred to Phase 2, EventSource auto-reconnects
3. **Error event handling?** - Log only, SseErrorEvent type exists but UI handling deferred
4. **Kotlin/JS types missing?** (B-1) - RESOLVED: Types ARE exported, just need `copyKotlinJsLibsToVsc`
5. **TypeScript literal types?** (MC-1) - RESOLVED: Define TS-side `SseEventTypeValues` with `as const`
6. **outFactory prop?** (MC-3) - RESOLVED: Not included, SSE client uses console directly

### For Human Review
None - all review concerns addressed.

---

## 8. File Summary

| File Path | Action |
|-----------|--------|
| `thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts` | CREATE |
| `thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts` | CREATE |
| `thorg-core-shared-ts/src/core/thorgClient/sse/index.ts` | CREATE |
| `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts` | CREATE |
| `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts` | MODIFY |
| `thorg-core-shared-ts/src/core/thorgClient/index.ts` | MODIFY |
| `webview/thorg/context/ThorgSSEClientContext.tsx` | CREATE |
| `webview/thorg/index.tsx` | MODIFY |
| `thorg-presentation/.../ThorgViewVSC/ThorgViewVSC.types.ts` | MODIFY |
| `thorg-presentation/.../ThorgViewVSC/ThorgViewVSC.tsx` | MODIFY |
| `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.eventDelivery.integtest.ts` | CREATE |

---

## 9. Implementation Order Dependency Graph

```
Phase 6.0 (Copy Kotlin/JS artifacts)
    |
    v
Phase 6.1 (ThorgSSEClient Interface + TS Literal Types)
    |
    v
Phase 6.2 (SSE Wiring)
    |
    v
Phase 6.3 (ThorgSSEClientImpl)
    |
    +------------------+
    |                  |
    v                  v
Phase 6.4          Phase 6.7
(Context)          (Integration Test)
    |
    v
Phase 6.5 (Webview Integration)
    |
    v
Phase 6.6 (ThorgViewVSC)
```

Note: Phase 6.7 (Integration Test) can be developed in parallel with Phases 6.4-6.6 as it only depends on Phase 6.3.
