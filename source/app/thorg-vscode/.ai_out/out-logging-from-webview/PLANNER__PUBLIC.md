# Implementation Plan: Route Webview Logging to Extension (Revision 2)

## Revision Summary

This revision addresses feedback from the PLAN_REVIEWER:

| Feedback Item | Decision | Rationale |
|---------------|----------|-----------|
| **CRITICAL**: Circular dependency | **INCORPORATED** | `WebviewLogSink` will inject `WebviewApi<unknown>` directly instead of `WebviewMessageHandler` |
| **HIGH**: LogSink exposure | **INCORPORATED** | Add `getLogSink(): LogSink` method to `MainOutFactory` |
| **MEDIUM**: validators.ts update | **INCORPORATED** | Explicitly documented in Phase 1 |
| **Simplification**: Eliminate WebviewOutFactory | **INCORPORATED** | Factory logic inlined in `index.tsx`; Phase 3 removed |

---

## 1. Problem Understanding

**Goal:** Route `Out`/`OutFactory` logging from the webview to the VSCode extension, so that webview logs appear in the extension's output channel and rotating log files (alongside main extension logs).

**Key Constraints:**
- Follow existing architecture patterns (LogSink, OutFactory, messaging system)
- Push logic down to lowest allowed layer (thorg-vscode-shared-ts or thorg-core-shared-ts)
- Maintain separation: webview has no direct access to VSCode APIs
- Keep the solution simple (PARETO: 80/20)

**Assumptions:**
- Webview initialization happens before logging (must handle initialization timing)
- Log messages should be fire-and-forget (no awaiting response from extension)
- The existing `LogMessage` type will be modified to carry full `LogEntry`

---

## 2. High-Level Architecture

### Data Flow

```
[Webview]                        [Extension]
    |                                 |
OutGeneral                            |
    |                                 |
LogEntryFactory (creates LogEntry)    |
    |                                 |
WebviewLogSink                        |
    |   (wraps LogEntry in LogMessage)
    v                                 |
vscodeApi.postMessage(LogMessage)     |
    |                                 |
    +----- window.postMessage() ----->|
                                      v
                          ExtensionMessageHandler.on('log')
                                      |
                                      v
                          WebviewLogReceiver.handleLogMessage()
                                      |
                          (extracts LogEntry from LogMessage)
                                      v
                          MainOutFactory.getLogSink()
                                      |
                          OutputChannel + File Sinks
```

### Key Design Decisions

1. **WebviewLogSink directly uses `WebviewApi<unknown>`** - Avoids circular dependency with `WebviewMessageHandler` which requires `OutFactory` in its constructor.

2. **No WebviewOutFactory class needed** - The wiring is simple enough to inline in `index.tsx`, reducing file count.

3. **LogMessage carries full LogEntry** - Preserves all metadata (origin, sequence number, timestamp, class name) for debugging.

4. **MainOutFactory exposes LogSink** - New `getLogSink()` method returns an aggregate of all sinks.

---

## 3. Implementation Phases

### Phase 1: Extend LogMessage to carry LogEntry

**Goal:** Enable LogMessage to carry the full LogEntry structure.

**Components Affected:**
- `thorg-vscode-shared-ts/src/messages/types.ts`
- `thorg-vscode-shared-ts/src/messages/validators.ts`

**Key Steps:**

1. Import `LogEntry` type from `thorg-core-shared-ts` in `types.ts`

2. Modify `LogMessage` interface:
   ```typescript
   export interface LogMessage extends BaseMessage {
     type: 'log';
     logEntry: LogEntry;  // Full serialized LogEntry from webview
   }
   ```

3. Remove old fields: `level`, `message`, `values` (now carried in `logEntry`)

4. Update `validators.ts`:
   - The `isValidThorgMessage` function only checks `msg.type === 'log'`, which remains unchanged
   - **No changes needed** to validators since we rely on TypeScript compile-time types for internal code, and the type check (`type === 'log'`) is sufficient

**Dependencies:** None

**Verification:** TypeScript compiles without errors; existing tests pass (if any use LogMessage, update them).

---

### Phase 2: Create WebviewLogSink

**Goal:** Create a LogSink that sends log entries to the extension via VSCode API.

**Components Affected:**
- NEW: `thorg-vscode-shared-ts/src/logging/WebviewLogSink.ts`
- `thorg-vscode-shared-ts/src/index.ts` (export)

**Key Steps:**

1. Create `WebviewLogSink` class implementing `LogSink`

2. **Inject `WebviewApi<unknown>` directly** (NOT `WebviewMessageHandler`) to avoid circular dependency:
   ```typescript
   import { LogSink, LogEntry } from 'thorg-core-shared-ts';
   import { LogMessage } from '../messages/types';
   import { enrichMessage } from '../messages/validators';
   import { WebviewApi } from '../messaging/WebviewMessageHandler';

   export class WebviewLogSink implements LogSink {
     constructor(private readonly vscodeApi: WebviewApi<unknown>) {}

     async logImpl(logEntry: LogEntry): Promise<void> {
       const logMessage: LogMessage = {
         type: 'log',
         logEntry,
       };
       this.vscodeApi.postMessage(enrichMessage(logMessage));
     }
   }
   ```

3. Handle case where vscodeApi might fail (defensive):
   - Wrap in try/catch, fall back to console.error on failure

4. Export from `thorg-vscode-shared-ts/src/index.ts`

**File location:** `thorg-vscode-shared-ts/src/logging/WebviewLogSink.ts`

**Dependencies:** Phase 1

**Verification:** Unit test that WebviewLogSink calls postMessage with correct LogMessage structure.

---

### Phase 3: Add getLogSink() to MainOutFactory

**Goal:** Expose the aggregate sink from MainOutFactory for WebviewLogReceiver to use.

**Components Affected:**
- `src/vscode/logging/factory/MainOutFactory/MainOutFactory.ts`

**Key Steps:**

1. Add public method `getLogSink()`:
   ```typescript
   public getLogSink(): LogSink {
     return new AggregateSink([
       new NoThrowLogSinkDecorator(this.outputChannelLogSink),
       new NoThrowLogSinkDecorator(this.winstonDailyRotatingFileSink)
     ]);
   }
   ```

2. Note: Using `NoThrowLogSinkDecorator` ensures that sink failures don't propagate to the WebviewLogReceiver

**Dependencies:** None (can be done in parallel with Phase 2)

**Verification:** Unit test that getLogSink() returns a working aggregate sink.

---

### Phase 4: Create WebviewLogReceiver (Extension Side)

**Goal:** Receive log messages from webview and forward to extension logging infrastructure.

**Components Affected:**
- NEW: `src/vscode/logging/WebviewLogReceiver.ts`

**Key Steps:**

1. Create `WebviewLogReceiver` class implementing `Disposable`

2. Constructor takes: `ExtensionMessageHandler`, `LogSink`
   ```typescript
   import { Disposable } from 'vscode';
   import { ExtensionMessageHandler, LogMessage, UnsubscribeFunction } from 'thorg-vscode-shared-ts';
   import { LogSink } from 'thorg-core-shared-ts';

   export class WebviewLogReceiver implements Disposable {
     private readonly unsubscribe: UnsubscribeFunction;

     constructor(
       extensionMessageHandler: ExtensionMessageHandler,
       private readonly logSink: LogSink
     ) {
       this.unsubscribe = extensionMessageHandler.on('log', this.handleLog.bind(this));
     }

     private async handleLog(message: LogMessage): Promise<void> {
       await this.logSink.logImpl(message.logEntry);
     }

     dispose(): void {
       this.unsubscribe();
     }
   }
   ```

3. Error handling: The `NoThrowLogSinkDecorator` on the injected sink handles errors

**File location:** `src/vscode/logging/WebviewLogReceiver.ts`

**Dependencies:** Phase 1, Phase 3

**Verification:** Unit test with mock message handler and mock sink.

---

### Phase 5: Wire Up Webview Entry Point

**Goal:** Replace `ConsoleOutFactory` with a webview-routed OutFactory in the webview entry point.

**Components Affected:**
- `webview/thorg/index.tsx`

**Key Steps:**

1. Import required items:
   ```typescript
   import { WebviewLogSink } from 'thorg-vscode-shared-ts';
   import { OutGeneral, NoThrowLogSinkDecorator } from 'thorg-core-shared-ts';
   ```

2. Declare VSCode API type (standard webview pattern):
   ```typescript
   declare function acquireVsCodeApi(): { postMessage(message: unknown): void };
   ```

3. Create OutFactory inline (replacing `ConsoleOutFactory`):
   ```typescript
   const logEntryFactory = new LogEntryFactory(ClientLogOrigin.WEBVIEW_MAIN);
   const logLevelProvider = new AllowAllLogLevelProvider();

   // Acquire VSCode API and create webview logging sink
   const vscodeApi = acquireVsCodeApi();
   const webviewLogSink = new NoThrowLogSinkDecorator(new WebviewLogSink(vscodeApi));

   // Create a simple OutFactory
   const webviewOutFactory: OutFactory = {
     getOutForClass(className: string): Out {
       return new OutGeneral(className, webviewLogSink, logLevelProvider, logEntryFactory);
     }
   };
   ```

4. Replace `consoleOutFactory` with `webviewOutFactory` in the render tree

**Dependencies:** Phase 2

**Verification:** Manual test - open webview, check extension output channel for logs.

---

### Phase 6: Wire Up Extension Side

**Goal:** Connect WebviewLogReceiver to ThorgTabView.

**Components Affected:**
- `src/vscode/webview/mainTab/ThorgTabView.ts`
- `src/vscode/webview/mainTab/ThorgTabViewFactory.ts` (or caller)

**Key Steps:**

1. Modify `ThorgTabViewFactory` (or wherever `ThorgTabView` is created):
   - Pass `MainOutFactory` (or just `LogSink` from it) to ThorgTabView

2. In `ThorgTabView` constructor:
   ```typescript
   // After creating messageHandler
   this.webviewLogReceiver = new WebviewLogReceiver(
     this.messageHandler,
     mainOutFactory.getLogSink()  // or the passed LogSink
   );
   ```

3. Add to ThorgTabView disposal:
   ```typescript
   dispose(): void {
     this.webviewLogReceiver.dispose();
     // ... existing disposal
   }
   ```

**Dependencies:** Phase 3, Phase 4

**Verification:** Integration test - send log message from mock webview, verify it appears in sink.

---

## 4. Technical Considerations

### Initialization Timing

The webview runs in an iframe. The sequence is:
1. Webview HTML loads
2. JavaScript bundle executes
3. `acquireVsCodeApi()` is called immediately at module level
4. `WebviewLogSink` is created with the API
5. Logging is immediately operational

Since `acquireVsCodeApi()` is synchronous and available immediately when the webview script runs, there is no initialization timing issue.

### Log Entry Origin

Webview already uses `ClientLogOrigin.WEBVIEW_MAIN` via `LogEntryFactory`. This is already set up correctly in `index.tsx` and will be preserved.

### Error Handling

- `WebviewLogSink`: Wrap postMessage in try/catch, fallback to console.error
- `WebviewLogReceiver`: Uses `NoThrowLogSinkDecorator` so sink errors don't crash the listener
- Extension side handles malformed messages via type checking

### Performance

- Logging is fire-and-forget (no awaiting)
- Log entries are small JSON objects
- No batching needed for typical usage

### Serialization

`LogEntry` contains `ValSerialized[]` which is already designed for JSON serialization. The `JSON.parse(JSON.stringify(logEntry))` round-trip works correctly.

---

## 5. Testing Strategy

### Unit Tests

1. **WebviewLogSink tests** (`thorg-vscode-shared-ts/src/logging/WebviewLogSink.test.ts`)
   - GIVEN a mock vscodeApi, WHEN logImpl is called with LogEntry, THEN postMessage is called with correct LogMessage
   - GIVEN a failing postMessage, WHEN logImpl is called, THEN error is caught (no throw)

2. **WebviewLogReceiver tests** (`src/vscode/logging/WebviewLogReceiver.test.ts`)
   - GIVEN mock messageHandler and sink, WHEN constructed, THEN registers listener for 'log'
   - GIVEN a LogMessage, WHEN listener fires, THEN sink.logImpl is called with logEntry
   - GIVEN a constructed receiver, WHEN dispose called, THEN unsubscribe is called

3. **MainOutFactory.getLogSink tests** (add to existing test file)
   - GIVEN a MainOutFactory, WHEN getLogSink called, THEN returns working AggregateSink

### Integration Tests

1. **Message flow test** (`src/vscode/logging/WebviewLogReceiver.integtest.ts`)
   - Create real ExtensionMessageHandler and mock webview panel
   - Simulate postMessage from webview with LogMessage
   - Verify LogEntry appears in mock sink

### Manual Testing

1. Open Thorg webview in VSCode
2. Trigger an action that logs (e.g., component mount)
3. Check Thorg output channel for webview logs (should show WEBVIEW_MAIN origin)
4. Check rotating log file for webview entries

---

## 6. Key Interfaces/Types

### Modified: LogMessage (thorg-vscode-shared-ts)

```typescript
// thorg-vscode-shared-ts/src/messages/types.ts
import { LogEntry } from 'thorg-core-shared-ts';

export interface LogMessage extends BaseMessage {
  type: 'log';
  logEntry: LogEntry;
}
```

### New: WebviewLogSink (thorg-vscode-shared-ts)

```typescript
// thorg-vscode-shared-ts/src/logging/WebviewLogSink.ts
import { LogSink, LogEntry } from 'thorg-core-shared-ts';
import { WebviewApi } from '../messaging/WebviewMessageHandler';

export class WebviewLogSink implements LogSink {
  constructor(private readonly vscodeApi: WebviewApi<unknown>);

  async logImpl(logEntry: LogEntry): Promise<void>;
}
```

### Modified: MainOutFactory (src/vscode)

```typescript
// Add to existing class
public getLogSink(): LogSink;
```

### New: WebviewLogReceiver (src/vscode)

```typescript
// src/vscode/logging/WebviewLogReceiver.ts
import { Disposable } from 'vscode';
import { ExtensionMessageHandler, LogMessage } from 'thorg-vscode-shared-ts';
import { LogSink } from 'thorg-core-shared-ts';

export class WebviewLogReceiver implements Disposable {
  constructor(
    extensionMessageHandler: ExtensionMessageHandler,
    logSink: LogSink
  );

  dispose(): void;
}
```

---

## 7. Files Summary

### New Files (2)
1. `thorg-vscode-shared-ts/src/logging/WebviewLogSink.ts`
2. `src/vscode/logging/WebviewLogReceiver.ts`

### Modified Files (4)
1. `thorg-vscode-shared-ts/src/messages/types.ts` - LogMessage change
2. `thorg-vscode-shared-ts/src/index.ts` - export WebviewLogSink
3. `src/vscode/logging/factory/MainOutFactory/MainOutFactory.ts` - add getLogSink()
4. `webview/thorg/index.tsx` - use WebviewLogSink instead of ConsoleOutFactory

### Test Files to Create (2)
1. `thorg-vscode-shared-ts/src/logging/WebviewLogSink.test.ts`
2. `src/vscode/logging/WebviewLogReceiver.test.ts`

---

## 8. Summary

This is a streamlined 80/20 solution:
- **2 new files** (down from 4 in original plan)
- **Clear data flow**: webview -> postMessage -> extension -> sinks
- **No circular dependencies**: WebviewLogSink uses WebviewApi directly
- **Follows existing patterns**: LogSink, OutFactory, messaging
- **All reviewer feedback addressed**

The main work is:
1. Update LogMessage type to carry LogEntry
2. Create WebviewLogSink that posts messages
3. Expose LogSink from MainOutFactory
4. Create WebviewLogReceiver that forwards to sinks
5. Wire both ends
