# thorg-vscode-shared-ts

## Layer Classification
**Green** (NodeJS-free, React-free)

## Dependencies
- **Depends on:** `thorg-core-shared-ts` (logging, disposable interfaces)
- **Depended on by:** `thorg-vscode/src`, `thorg-vscode/webview`
- **MUST NOT depend on:**
  - NodeJS libraries (browser-safe requirement)
  - React (shared library constraint)

## About
Shared types and messaging infrastructure for communication between VSCode extension and webviews.

## Architecture

### Messaging (Unidirectional: Webview -> Extension only)

The messaging system supports Webview-to-Extension communication for logging.
Extension-to-Webview direction is intentionally disabled (types exist but are `never`).

- **Webview -> Extension:** `log` (structured logging with values)

### Focus State

Focus information flows via SSE (Server-Sent Events):
1. User focuses note in editor
2. Extension sends focus event to server
3. Server broadcasts `noteInFocus` SSE event to webview
4. Webview receives `noteId` directly via SSE

**NOTE:** On webview open, focus shows "Waiting for focus events..." until user changes focus.
This is because SSE broadcasts changes, not current state.

## Key Components

### Message Types
- `src/messages/types.ts` - Message interfaces using discriminated unions
- `src/messages/MessageType.ts` - String literal message type definitions
- `ExtensionToWebviewMessageType` is `never` (direction intentionally disabled)

### Message Handlers
- `ExtensionMessageHandler` (`src/messaging/ExtensionMessageHandler.ts`) - Extension-side: receives logs from webview
- `WebviewMessageHandler` (`src/messaging/WebviewMessageHandler.ts`) - Webview-side: sends logs to extension
- Implementations in `src/messaging/impl/`

Both handlers implement `Disposable` for proper resource cleanup. (MUST be called on Shutdown of VSCode extension or webview)