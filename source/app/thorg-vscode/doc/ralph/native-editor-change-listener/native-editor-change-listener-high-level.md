# Native Editor Change Listener

## Problem Statement
The native VSCode markdown editor needs to send content changes to the thorg-server so the WYSIWYG webview can stay synchronized. The server already has the `sendChangeFromNative` API endpoint ready; we need the client-side listener to invoke it.

## Goals
- Send debounced (300ms) document content to server when user edits markdown in native editor
- Only track the active editor (not all open editors)
- Follow thin-client principle: send all `.md` files, let server determine vault membership

## Non-Goals (Out of Scope)
- User notifications for server errors (webview UI handles this)
- Client-side logging of server responses (server handles logging)
- Tracking changes in non-active editors
- Handling the SSE response from server (separate concern - webview listens for SSE)

## Solution Overview
Create a new listener in `src/vscode/listener/` that subscribes to `onDidChangeTextDocument` and `onDidChangeActiveTextEditor`. When the active editor is a markdown file and content changes, debounce for 300ms then send the full document to the server via `MarkdownEditorThorgServerClient.sendChangeFromNative()`. Flush pending changes immediately when switching editors.

## User-Facing Behavior

- **Behavior: Live sync to webview**
  - GIVEN a markdown file is open in the active VSCode editor
  - WHEN the user types/edits the document
  - AND 300ms passes without further edits
  - THEN the full document content is sent to the server via `sendChangeFromNative`

- **Behavior: Flush on editor switch**
  - GIVEN the user has a pending debounced change in the current editor
  - WHEN the user switches to a different editor
  - THEN the pending change is sent immediately (flushed)
  - AND the listener begins tracking the new editor (if it's a markdown file)

- **Behavior: Non-markdown ignored**
  - GIVEN a non-markdown file is the active editor
  - WHEN the user types
  - THEN no change is sent to the server

- **Behavior: Fire-and-forget**
  - GIVEN a change is sent to the server
  - WHEN the server responds with any status (PROCESSED, DROPPED_AS_ECHO, MALFORMED, etc.)
  - THEN no client-side action is taken (server handles logging/propagation)

## Key Decisions
| Decision | Choice | Rationale |
|----------|--------|-----------|
| Debounce timing | 300ms | Balance between responsiveness and network efficiency |
| Flush on switch | Yes | Thin-client: don't lose changes, let server handle multiple views |
| File filtering | Client checks `.md` extension only | Server is authoritative for vault membership |
| Error handling | Fire-and-forget | Server logs errors; webview UI shows MALFORMED state |
| Active editor only | Yes | API is `active-markdown-editor`; one WYSIWYG sync target |

## Key Types & Interfaces
| Type/Interface | Purpose | Location | Key Fields/Methods |
|----------------|---------|----------|-------------------|
| `ActiveMarkdownNativeEditorChangeListener` | Manages VSCode subscriptions | `src/vscode/listener/ActiveMarkdownNativeEditorChangeListener/` | `dispose()` |
| `ActiveMarkdownNativeEditorChangeHandler` | Handler interface | Same directory | `handleChange(filePath, content, timestamp)` |
| `SendToServerMarkdownNativeEditorChangeHandler` | Handler impl | `impl/` subdirectory | Calls `sendChangeFromNative` |

## Components / Architecture
```
VSCode Events
    │
    ├─ onDidChangeTextDocument ──┐
    │                            ▼
    │              ActiveMarkdownNativeEditorChangeListener
    │                            │
    ├─ onDidChangeActiveTextEditor ──► (flush pending, switch tracking)
    │                            │
    │                            ▼
    │              [Debounce 300ms]
    │                            │
    │                            ▼
    │              ActiveMarkdownNativeEditorChangeHandler (interface)
    │                            │
    │                            ▼
    │              SendToServerMarkdownNativeEditorChangeHandler
    │                            │
    │                            ▼
    │              ThorgClientProvider.getClient()
    │                            │
    │                            ▼
    │              activeMarkdownEditorClient.sendChangeFromNative()
    │                            │
    │                            ▼
                   Thorg Server (broadcasts SSE to webview)
```

## Success Criteria
- [x] Document changes in active markdown editor are debounced and sent to server
- [x] Switching editors flushes pending change before switching
- [x] Non-markdown files are ignored
- [x] Listener follows established patterns (Disposable, constructor injection, OutFactory)
- [x] Tests cover key behaviors
- [x] `./compile.sh` passes

## Phases Overview
| Phase | Name | Summary | Status |
|-------|------|---------|--------|
| 01 | implementation | Implement listener, handler interface, and server handler | ✅ DONE |

See completed task file(s) in `./tasks/done/` for details.

## Open Questions (if any)
- None - requirements are clear
