# Phase 6: TypeScript Client (Adjusted)

## Objective

Implement type-safe TypeScript client for SSE consumption with simple React state management.

## Architecture Overview

```
+---------------------------------------------------------------+
|  ThorgViewVSC.tsx (thorg-presentation)                        |
|  - Uses ThorgSSEClient to connect to SSE stream               |
|  - Manages focus note state with React useState               |
|  - Displays SSE-received data in UI                           |
+---------------------------------------------------------------+
                              |
                              v
+---------------------------------------------------------------+
|  SSE Wiring Module (thorg-core-shared-ts)                     |
|  - ThorgSSEClient interface                                   |
|  - SseEventHandlers type contract                             |
|  - createSseConnection() function                             |
|  - Dispatches events to handlers                              |
+---------------------------------------------------------------+
                              |
                              v
+---------------------------------------------------------------+
|  Kotlin/JS Generated Types (from thorgCoreShared)             |
|  - SseEvent, NoteInFocusSseEvent, SseEventTypes               |
+---------------------------------------------------------------+
```

**Key Difference from Original Plan**: No Zustand store. Simple React state in the view component.

## Wiring Path: Extension Host to Webview

The SSE client follows the exact same wiring pattern as the existing `ThorgServerClient`.

### Existing Pattern (ThorgServerClient)

```
Extension Host
      |
      | postMessage({ type: 'initialize', serverBaseUrl, ... })
      v
InitDataProvider (webview/thorg/context/InitDataContext.tsx)
      |
      | provides initializationData.serverBaseUrl
      v
ThorgServerClientProvider (webview/thorg/context/ThorgServerClientContext.tsx)
      |
      | creates ThorgServerClient via ThorgClientFactory
      | exposes useThorgServerClient() hook
      v
App (webview/thorg/index.tsx)
      |
      | const { thorgServerClient } = useThorgServerClient();
      v
ThorgViewVSC (thorg-presentation)
      |
      | receives thorgServerClient as prop
```

### SSE Client Wiring (Following Same Pattern)

**New Files in webview layer:**

1. **`webview/thorg/context/ThorgSSEClientContext.tsx`** (NEW)

```typescript
// webview/thorg/context/ThorgSSEClientContext.tsx
import React, { createContext, useContext, useMemo, useEffect, useState } from 'react';
import { ThorgSSEClient, ThorgSSEClientImpl } from 'thorg-core-shared-ts';
import { useInitData } from './InitDataContext';

interface ThorgSSEClientContextType {
  thorgSSEClient: ThorgSSEClient | null;
}

const ThorgSSEClientContext = createContext<ThorgSSEClientContextType | undefined>(undefined);

/**
 * Provider component that manages Thorg SSE client state.
 * Parallel to ThorgServerClientProvider - uses same initializationData source.
 */
export const ThorgSSEClientProvider: React.FC<{
  children: React.ReactNode;
}> = ({ children }) => {
  const [thorgSSEClient, setThorgSSEClient] = useState<ThorgSSEClient | null>(null);
  const { initializationData } = useInitData();

  // Create SSE client when initialization data becomes available
  useEffect(() => {
    if (!initializationData || !('serverBaseUrl' in initializationData)) {
      return;
    }

    const client = new ThorgSSEClientImpl(initializationData.serverBaseUrl);
    setThorgSSEClient(client);
  }, [initializationData]);

  const contextValue = useMemo(
    (): ThorgSSEClientContextType => ({
      thorgSSEClient,
    }),
    [thorgSSEClient]
  );

  return <ThorgSSEClientContext.Provider value={contextValue}>{children}</ThorgSSEClientContext.Provider>;
};

/**
 * Hook to access Thorg SSE client from any component
 */
export const useThorgSSEClient = (): ThorgSSEClientContextType => {
  const context = useContext(ThorgSSEClientContext);

  if (context === undefined) {
    throw new Error('useThorgSSEClient must be used within a ThorgSSEClientProvider');
  }

  return context;
};
```

2. **Update `webview/thorg/index.tsx`**

```typescript
// Add import
import { ThorgSSEClientProvider, useThorgSSEClient } from './context/ThorgSSEClientContext';

// Update App component
const App = () => {
  const theme = useVSCodeTheme();
  const { focusNoteInfo } = useFocusNote();
  const { thorgServerClient } = useThorgServerClient();
  const { thorgSSEClient } = useThorgSSEClient(); // NEW

  return (
    <div ...>
      <ThorgViewVSC
        theme={theme}
        focusNoteInfo={focusNoteInfo}
        thorgServerClient={thorgServerClient}
        thorgSSEClient={thorgSSEClient}  // NEW
      />
    </div>
  );
};

// Update provider tree
root.render(
  <React.StrictMode>
    <InitDataProvider outFactory={consoleOutFactory}>
      <ThorgServerClientProvider outFactory={consoleOutFactory}>
        <ThorgSSEClientProvider>  {/* NEW - nested inside InitDataProvider */}
          <FocusNoteProvider outFactory={consoleOutFactory}>
            <App />
          </FocusNoteProvider>
        </ThorgSSEClientProvider>
      </ThorgServerClientProvider>
    </InitDataProvider>
  </React.StrictMode>
);
```

### Key Points

| Aspect | How It Works |
|--------|--------------|
| `serverBaseUrl` origin | Extension host sends via `postMessage` at initialization |
| `serverBaseUrl` access | `InitDataProvider` stores it, both clients read from `useInitData()` |
| Client instantiation | Each Context Provider creates its own client instance |
| No additional messaging | SSE client reuses existing `initializationData` - no new messages needed |

## Tasks

### 6.1 ThorgSSEClient Interface

**Location**: `thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`

This is the SSE equivalent of `ThorgServerClient`. While `ThorgServerClient` handles request/response communication, `ThorgSSEClient` handles server-push events.

```typescript
// thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts
import { SseEvent, NoteInFocusSseEvent, SseEventTypes } from 'ThorgKotlinMP-thorgCoreShared';
import { ServerBaseUrl } from '../util';

/**
 * Handler type contract for SSE events.
 * TypeScript enforces correct event type for each handler.
 *
 * UPDATE THIS when adding new SSE event types.
 */
export type SseEventHandlers = {
  [SseEventTypes.NOTE_IN_FOCUS]: (event: NoteInFocusSseEvent) => void;
  // Add new event handlers here when new events are added
};

/**
 * Connection handle returned by SSE client.
 * Allows caller to close the connection when done.
 */
export interface SseConnection {
  /** Close the SSE connection. */
  close(): void;
}

/**
 * Client interface for SSE (Server-Sent Events) communication.
 *
 * This is the push-based counterpart to ThorgServerClient (request/response).
 * Use ThorgServerClient for querying data, use ThorgSSEClient for receiving
 * real-time updates from the server.
 */
export interface ThorgSSEClient {
  /** The base URL this client connects to. */
  readonly baseUrl: ServerBaseUrl;

  /**
   * Connect to the main webview SSE stream.
   *
   * @param handlers Event handlers for each SSE event type
   * @returns Connection handle for closing the connection
   */
  connectToMainWebviewStream(handlers: SseEventHandlers): SseConnection;
}
```

### 6.2 SSE Wiring Module

**Location**: `thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`

```typescript
// thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts
import { SseEvent, SseEventTypes } from 'ThorgKotlinMP-thorgCoreShared';
import { SseEventHandlers, SseConnection } from '../ThorgSSEClient';
import { ServerBaseUrl } from '../../util';

/**
 * Creates an SSE connection with type-safe event dispatch.
 *
 * @param baseUrl Server base URL
 * @param streamPath Relative path to the SSE endpoint
 * @param handlers Event handlers for each event type
 * @returns Connection handle for closing
 */
export function createSseConnection(
  baseUrl: ServerBaseUrl,
  streamPath: string,
  handlers: SseEventHandlers
): SseConnection {
  const url = `${baseUrl}${streamPath}`;
  const eventSource = new EventSource(url);

  eventSource.onmessage = (msg) => {
    const event: SseEvent = JSON.parse(msg.data);

    // Type-safe dispatch with unknown event handling
    if (!(event.eventType in handlers)) {
      console.warn(`[SSE] Unknown event type: [${event.eventType}]`);
      return;
    }

    const handler = handlers[event.eventType as keyof SseEventHandlers];
    if (handler) {
      handler(event as Parameters<typeof handler>[0]);
    }
  };

  eventSource.onerror = (error) => {
    // EventSource auto-reconnects with Last-Event-ID
    // Log but don't throw - connection will retry
    console.error('[SSE] Connection error:', error);
  };

  return {
    close: () => eventSource.close(),
  };
}
```

**Note on console.error**: Browser-context code in `thorg-core-shared-ts` uses `console` for logging since the `Out` interface may not be fully wired in all browser contexts. This is acceptable for MVP. Future enhancement could accept an optional logging callback.

### 6.3 ThorgSSEClient Implementation

**Location**: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts`

```typescript
// thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts
import { ThorgSSEClient, SseEventHandlers, SseConnection } from '../ThorgSSEClient';
import { createSseConnection } from '../sse/sseEventWiring';
import { ServerBaseUrl } from '../../util';

const SSE_STREAM_PATHS = {
  MAIN_WEBVIEW: '/sse/per-view/thorg-main-webview',
} as const;

export class ThorgSSEClientImpl implements ThorgSSEClient {
  readonly baseUrl: ServerBaseUrl;

  constructor(baseUrl: ServerBaseUrl) {
    this.baseUrl = baseUrl;
  }

  connectToMainWebviewStream(handlers: SseEventHandlers): SseConnection {
    return createSseConnection(
      this.baseUrl,
      SSE_STREAM_PATHS.MAIN_WEBVIEW,
      handlers
    );
  }
}
```

### 6.4 Export Additions

**Location**: `thorg-core-shared-ts/src/core/thorgClient/index.ts`

Add the following exports:

```typescript
// thorg-core-shared-ts/src/core/thorgClient/index.ts

// Existing exports...

// SSE Client (NEW)
export { ThorgSSEClient, SseEventHandlers, SseConnection } from './ThorgSSEClient';
export { ThorgSSEClientImpl } from './impl/ThorgSSEClientImpl';
```

### 6.5 ThorgViewVSC Integration

**Location**: `thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.tsx`

Replace the placeholder "Panel 1" content (lines 196-202) with SSE-received focus note info.

**Changes to ThorgViewVSC.types.ts**:

```typescript
// Add ThorgSSEClient to props
import { ThorgServerClient, ThorgSSEClient } from 'thorg-core-shared-ts';

export interface ThorgViewVSCProps {
  theme: ThemeProperties;
  focusNoteInfo?: FocusNoteInfo | null;
  thorgServerClient: ThorgServerClient | null;
  thorgSSEClient: ThorgSSEClient | null; // NEW
}
```

**Changes to ThorgViewVSC.tsx**:

```typescript
// Add imports
import { ThorgSSEClient, SseEventTypes, NoteInFocusSseEvent } from 'thorg-core-shared-ts';

// Add SSE focus state
interface SseFocusState {
  noteId: string;
  previousNoteId: string | null;
  receivedAt: number;
}

export const ThorgViewVSC: React.FC<ThorgViewVSCProps> = ({
  theme,
  focusNoteInfo,
  thorgServerClient,
  thorgSSEClient  // NEW
}) => {
  // ... existing state ...

  // NEW: SSE-received focus note state
  const [sseFocusState, setSseFocusState] = useState<SseFocusState | null>(null);

  // NEW: Connect to SSE stream
  useEffect(() => {
    if (!thorgSSEClient) {
      return;
    }

    const connection = thorgSSEClient.connectToMainWebviewStream({
      [SseEventTypes.NOTE_IN_FOCUS]: (event: NoteInFocusSseEvent) => {
        setSseFocusState({
          noteId: event.noteId,
          previousNoteId: event.previousNoteId,
          receivedAt: Date.now(),
        });
      },
    });

    return () => connection.close();
  }, [thorgSSEClient]);

  // ... existing code ...

  // REPLACE: Panel 1 placeholder with SSE focus info
  <ThorgResizable.Panel initialSizePercent={30} minSizePercent={minSizePercent} theme={theme}>
    <div className={styles.panelContent} style={textPanelStyle}>
      <h3>SSE Focus Events</h3>
      {sseFocusState ? (
        <>
          <p>
            <strong>Focused Note:</strong> {sseFocusState.noteId}
          </p>
          {sseFocusState.previousNoteId && (
            <p>
              <strong>Previous:</strong> {sseFocusState.previousNoteId}
            </p>
          )}
          <p>
            <strong>Received:</strong> {new Date(sseFocusState.receivedAt).toLocaleTimeString()}
          </p>
        </>
      ) : (
        <p>Waiting for focus events...</p>
      )}
    </div>
  </ThorgResizable.Panel>
};
```

### 6.6 Stale Stream Detection (OPTIONAL - Phase 2)

**Status**: Deferred to Phase 2. EventSource auto-reconnects on errors, which is sufficient for MVP.

**Rationale**:
- Stale detection adds complexity (timers, cleanup logic)
- EventSource handles most network issues automatically
- Can be added later if real-world usage reveals need

If implemented later, add to `createSseConnection`:

```typescript
export function createSseConnection(
  baseUrl: ServerBaseUrl,
  streamPath: string,
  handlers: SseEventHandlers,
  options?: { staleTimeoutMs?: number }
): SseConnection {
  const url = `${baseUrl}${streamPath}`;
  const eventSource = new EventSource(url);

  // Stale stream detection (default 60s - 4 missed 15s heartbeats)
  const staleTimeoutMs = options?.staleTimeoutMs ?? 60_000;
  let lastEventTime = Date.now();

  const staleCheckInterval = setInterval(() => {
    const silentDuration = Date.now() - lastEventTime;
    if (silentDuration > staleTimeoutMs) {
      console.warn('[SSE] Stream appears stale, forcing reconnect');
      eventSource.close();
      // EventSource does not auto-reconnect after explicit close
      // Caller should handle reconnection if needed
    }
  }, 30_000);

  eventSource.onmessage = (msg) => {
    lastEventTime = Date.now();
    // ... rest of handler
  };

  return {
    close: () => {
      clearInterval(staleCheckInterval);
      eventSource.close();
    },
  };
}
```

### 6.7 Node.js Integration Test

**Location**: `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.integtest.ts`

This test verifies end-to-end SSE event delivery when focus changes.

```typescript
// thorg-core-ts/src/core/thorgClient/ThorgSSEClient.integtest.ts
import { describe, it, expect, beforeAll, afterAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import {
  ThorgServerClient,
  RecordVisitEventByPathRequest,
  VisitAction,
  Note,
} from 'thorg-core-shared-ts';
import * as http from 'http';

interface ReceivedSseEvent {
  eventType: string;
  noteId?: string;
  previousNoteId?: string | null;
  timestampMillis: number;
}

/**
 * Integration test for SSE event delivery.
 *
 * Verifies that:
 * 1. SSE connection can be established
 * 2. Focus events are delivered when notes are focused via API
 * 3. Events contain correct note IDs
 */
describe.sequential('ThorgSSEClient.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgSSEClient.integtest');
  let client: ThorgServerClient;
  let testNote1Path: string;
  let testNote2Path: string;
  let testNote1Id: string;
  let testNote2Id: string;

  beforeAll(async () => {
    out.infoNoWaiting('Starting SSE integration test setup...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();

    // Get two valid notes for testing focus changes
    const allNoteIds = (await client.getAllNoteIds()).ids;
    expect(allNoteIds.length).toBeGreaterThanOrEqual(2);

    const note1: Note = await client.getNoteById(allNoteIds[0]);
    const note2: Note = await client.getNoteById(allNoteIds[1]);

    testNote1Id = allNoteIds[0];
    testNote2Id = allNoteIds[1];
    testNote1Path = `${note1.vault}/${note1.name}.md`;
    testNote2Path = `${note2.vault}/${note2.name}.md`;

    out.infoNoWaiting('SSE integration test setup complete');
  }, 30_000);

  describe('GIVEN SSE connection to main webview stream', () => {
    it('WHEN focusing different notes THEN SSE events are received for each', async () => {
      // GIVEN: Collector for SSE events
      const receivedEvents: ReceivedSseEvent[] = [];
      const eventCollector = createSseEventCollector(
        `http://localhost:${client.port}/sse/per-view/thorg-main-webview`,
        receivedEvents
      );

      try {
        // Give SSE connection time to establish
        await waitForCondition(
          () => eventCollector.isConnected(),
          { checkIntervalMs: 50, timeoutMs: 5000 }
        );

        // WHEN: Focus note 1
        await focusNote(client, testNote1Path);

        // THEN: Wait for SSE event with polling
        await waitForCondition(
          () => receivedEvents.some(e => e.noteId === testNote1Id),
          { checkIntervalMs: 50, timeoutMs: 5000 }
        );

        // WHEN: Focus note 2
        await focusNote(client, testNote2Path);

        // THEN: Wait for second SSE event with polling
        await waitForCondition(
          () => receivedEvents.some(e => e.noteId === testNote2Id),
          { checkIntervalMs: 50, timeoutMs: 5000 }
        );

        // VERIFY: Both events received
        const note1Event = receivedEvents.find(e => e.noteId === testNote1Id);
        const note2Event = receivedEvents.find(e => e.noteId === testNote2Id);

        expect(note1Event).toBeDefined();
        expect(note1Event!.eventType).toBe('noteInFocus');

        expect(note2Event).toBeDefined();
        expect(note2Event!.eventType).toBe('noteInFocus');
        expect(note2Event!.previousNoteId).toBe(testNote1Id);

      } finally {
        eventCollector.close();
      }
    }, 15_000);
  });
});

// Helper: Focus a note via the visit event API
async function focusNote(
  client: ThorgServerClient,
  notePath: string
): Promise<void> {
  const request: RecordVisitEventByPathRequest = {
    notePath,
    action: VisitAction.FOCUS,
    timestampMillisSinceEpoch: Date.now(),
  };
  await client.enqueueVisitEventByNotePath(request);
  // Allow server to process the event
  await client.awaitSettled({ timeoutMillis: 2000 });
}

// Helper: Wait for condition with polling (NO BLIND DELAYS)
async function waitForCondition(
  condition: () => boolean,
  options: { checkIntervalMs: number; timeoutMs: number }
): Promise<void> {
  const startTime = Date.now();
  while (!condition()) {
    if (Date.now() - startTime > options.timeoutMs) {
      throw new Error(`Timeout waiting for condition after ${options.timeoutMs}ms`);
    }
    await new Promise(resolve => setTimeout(resolve, options.checkIntervalMs));
  }
}

// Helper: Create SSE event collector using Node.js http
function createSseEventCollector(
  url: string,
  events: ReceivedSseEvent[]
): { isConnected: () => boolean; close: () => void } {
  let connected = false;
  let request: http.ClientRequest | null = null;

  const urlObj = new URL(url);
  request = http.request(
    {
      hostname: urlObj.hostname,
      port: urlObj.port,
      path: urlObj.pathname,
      method: 'GET',
      headers: { Accept: 'text/event-stream' },
    },
    (res) => {
      connected = true;
      let buffer = '';

      res.on('data', (chunk) => {
        buffer += chunk.toString();
        const parsed = parseSseBuffer(buffer);
        events.push(...parsed.events);
        buffer = parsed.remaining;
      });

      res.on('error', (err) => {
        console.error('[TEST] SSE response error:', err);
      });
    }
  );

  request.on('error', (err) => {
    console.error('[TEST] SSE request error:', err);
  });

  request.end();

  return {
    isConnected: () => connected,
    close: () => {
      if (request) {
        request.destroy();
      }
    },
  };
}

// Helper: Parse SSE data buffer
function parseSseBuffer(raw: string): {
  events: ReceivedSseEvent[];
  remaining: string
} {
  const blocks = raw.split('\n\n');
  const remaining = blocks.pop() || '';
  const events = blocks
    .filter(block => block.includes('data:'))
    .map(block => {
      const dataLines = block
        .split('\n')
        .filter(line => line.startsWith('data:'))
        .map(line => line.substring(5).trim());
      const jsonStr = dataLines.join('');
      return JSON.parse(jsonStr) as ReceivedSseEvent;
    });
  return { events, remaining };
}
```

## File Structure Summary

```
webview/thorg/context/
  └── ThorgSSEClientContext.tsx           # Context provider (NEW)

webview/thorg/
  └── index.tsx                           # Updated with SSEClient wiring

thorg-core-shared-ts/src/core/thorgClient/
  ├── ThorgSSEClient.ts                   # Interface (NEW)
  ├── sse/
  │   └── sseEventWiring.ts               # Connection utility (NEW)
  ├── impl/
  │   └── ThorgSSEClientImpl.ts           # Implementation (NEW)
  └── index.ts                            # Export additions

thorg-core-ts/src/core/thorgClient/
  └── ThorgSSEClient.integtest.ts         # Integration test (NEW)

thorg-presentation/src/components/vsc/view/ThorgViewVSC/
  ├── ThorgViewVSC.tsx                    # Updated with SSE integration
  └── ThorgViewVSC.types.ts               # Updated with SSEClient prop
```

## Type Safety Guarantees

| Scenario | Caught At |
|----------|-----------|
| Kotlin adds field to `NoteInFocusSseEvent` | TypeScript compile time |
| Handler accesses wrong field | TypeScript compile time |
| `SseEventTypes.NOTE_IN_FOCUS` string changes | TypeScript compile time |
| Missing handler for new event type | TypeScript compile time (if added to `SseEventHandlers`) |
| Unknown event type from server | Runtime warning logged (graceful handling) |

## Acceptance Criteria

- [ ] `ThorgSSEClient` interface defined in `thorg-core-shared-ts`
- [ ] `ThorgSSEClientImpl` implementation created with `readonly baseUrl`
- [ ] `SseEventHandlers` type contract defined
- [ ] `createSseConnection` function implemented with unknown event handling
- [ ] `ThorgSSEClientContext` provider created in webview layer
- [ ] `webview/thorg/index.tsx` updated with SSEClient provider and wiring
- [ ] ThorgViewVSC updated to use SSE client
- [ ] Placeholder "Panel 1" replaced with SSE focus event display
- [ ] Exports added to `thorg-core-shared-ts/src/core/thorgClient/index.ts`
- [ ] ~~Stale stream detection implemented~~ (Deferred to Phase 2)
- [ ] Integration test verifies:
  - [ ] SSE connection establishment
  - [ ] Focus event delivery for note 1
  - [ ] Focus event delivery for note 2
  - [ ] Correct `previousNoteId` in second event
- [ ] No Zustand dependency
- [ ] No blind delays in tests (polling with 50ms interval, 5s timeout)

## Notes

### Why No Zustand?

The original plan assumed Zustand state management was already in place. Since it's not:
1. Simple React `useState` is sufficient for MVP
2. Zustand can be added later if state complexity grows
3. Fewer dependencies = simpler initial implementation

### Test Strategy

The integration test uses:
- `waitForCondition()` helper with polling (50ms check interval)
- 5 second timeout per condition
- `awaitSettled()` API to ensure server processes focus events
- Node.js `http` module for SSE consumption (EventSource not available in Node)

### Migration Path to Zustand

If Zustand is added later:
1. Extract `sseFocusState` to Zustand store
2. SSE handlers update store directly
3. Component subscribes to store slice
4. Minimal changes to SSE wiring code
