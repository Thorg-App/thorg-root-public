# Markdown Sync: High-Level Decisions

## Purpose

Synchronize content between VSCode native markdown editor and Thorg WYSIWYG webview editor.

## VSCode API

**Use `vscode.workspace.onDidChangeTextDocument`**

- Fires on content changes only (not cursor/selection moves)
- Unlike `onDidChangeTextEditorSelection` used by `ActiveEditorInteractionListener`

## Event Handling

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Pattern | Debounce | Send after user stops typing, not intermediate states |
| Interval | 300ms | Fast enough for responsiveness, batches typing bursts |
| Filtering | `.md` files only | Server validates vault paths (thin client) |
| Lifecycle | Always active after server init | KISS |

## Echo Handling

| Aspect | Decision |
|--------|----------|
| Client-side echo guard | No (for MVP) |
| Server-side echo detection | Yes (already implemented) |

Extra network calls may occur (server returns `DROPPED_AS_ECHO`), acceptable tradeoff for simplicity.

## Native Editor Refresh (Webview → Native)

| Aspect | Decision |
|--------|----------|
| SSE to native | Not needed for MVP |
| Refresh mechanism | Trust VSCode file watcher |

When webview edits, server writes to disk. VSCode detects file change and auto-reloads.

## Directory Structure

```
src/vscode/markdownSync/
├── MarkdownDocumentChangeListener.ts
├── MarkdownDocumentChangeHandler.ts              # interface
└── handler/
    └── MarkdownDocumentChangeSendToServerHandler.ts
```

New feature directory, separate from existing `listener/` structure.

## Data Flow (Native → Server)

```
onDidChangeTextDocument
  → filter .md
  → debounce 300ms
  → sendChangeFromNative()
  → server broadcasts to webview via SSE
```

## Future Optimization Candidates

- Client-side echo guard (timestamp-based) to reduce unnecessary network calls
- SSE listener for immediate programmatic refresh (vs file watcher delay)
- Scroll sync (separate concern, different throttle characteristics)

## Related Documentation

- [WYSIWYG Editor Server Modeling](thorg://notes/eaqefdkvzu7pg2z1is59r0d)
- [Markdown Change Client Infrastructure](.ai_out/tmp/markdown-change-client.md)
