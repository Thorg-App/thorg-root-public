# Component Interface

`./src/external/ThorgMarkdownEditor.tsx` - (ThorgMarkdownEditor) is the main component.

The editor is a **controlled component** designed for bi-directional sync with external systems (e.g., VSCode).

```typescript
interface UserEdit {
  outMarkdown: string;      // Markdown content after user edit
  timestampMillis: number;  // When the edit occurred (Date.now())
}

interface ThorgEditorProps {
  inMarkdown: string;                    // Markdown coming IN from external source
  onUserEdit: (edit: UserEdit) => void;  // Called only for user-initiated edits
}
```

## Design Boundary

This library is **purely UI** - it renders markdown and captures user edits. State synchronization (conflict resolution, deduplication, ordering) is the **caller's responsibility**.

The dev bootstrap (`src/internal/dev/DevBootstrapApp.tsx`) demonstrates this integration contract:
- Parent component holds shared state (`markdown`)
- Parent provides content to editor via `inMarkdown`
- Parent receives user edits via `onUserEdit`
- Parent decides when/how to propagate changes (e.g., focus-based sync guards)

## Key Behaviors

- **`inMarkdown`**: External content pushed to editor. Updates editor only if content differs.
- **`onUserEdit`**: Emits on user edits only. NOT called when `inMarkdown` prop updates the editor (prevents feedback loops).
- **`timestampMillis`**: Enables sync layer to handle ordering/deduplication.

## Sync Architecture (Server-Based via SSE)

The production integration uses **thorg-server** as the synchronization layer. Both VSCode extension and WYSIWYG webview communicate with the server - no direct messaging between them.

```
┌─────────────────┐       ┌─────────────────┐       ┌─────────────────┐
│ VSCode          │       │  thorg-server   │       │ Webview         │
│ Extension       │       │ (source of      │       │ (this library)  │
│                 │       │  truth)         │       │                 │
│  ┌───────────┐  │       │                 │       │  ┌───────────┐  │
│  │ API calls │──┼──────►│                 │◄──────┼──│ API calls │  │
│  └───────────┘  │       │                 │       │  └───────────┘  │
│  ┌───────────┐  │       │                 │       │  ┌───────────┐  │
│  │ SSE push  │◄─┼───────│                 │───────┼─►│ SSE push  │  │
│  └───────────┘  │       │                 │       │  └───────────┘  │
└─────────────────┘       └─────────────────┘       └─────────────────┘
```

**Communication flow:**
- **Client -> Server**: HTTP API calls (fast, ~5ms round trip)
- **Server -> Client**: SSE (Server-Sent Events) for push updates

**Why SSE over WebSockets:**
- Simpler than WebSocket - standard HTTP, auto-reconnect built-in
- Sufficient performance (~1ms P90 for 100K characters)
- Client->server uses API calls anyway; SSE handles server->client push

**Benefits:**
- Single source of truth (server manages shared state)
- Fewer communication lines (no VSCode<->Webview messaging)
- Synchronization logic lives in Kotlin (better tooling)
- Debuggable shared state (similar to Redux debugging)

The sync layer uses timestamps to deduplicate changes and prevent loops.
