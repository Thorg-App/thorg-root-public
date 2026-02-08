# ThorgMarkdownEditor Synchronization Guide

This document explains how to integrate `ThorgMarkdownEditor` with an external system (e.g., VSCode) while maintaining proper bidirectional synchronization.

## Overview

`ThorgMarkdownEditor` is a controlled component designed for bidirectional sync with external markdown sources. It accepts markdown via props and emits user edits via callback.

## Interface Contract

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

### `inMarkdown` Prop

- External content pushed to the editor
- Updates the editor only if content differs from current state
- Changes via this prop do NOT trigger `onUserEdit` (prevents feedback loops)

### `onUserEdit` Callback

- Emitted only when the user makes direct edits in the editor
- NOT called when `inMarkdown` prop updates the content
- Includes `timestampMillis` for ordering/deduplication in sync layer

## Integration Pattern: Focus-Based Sync Guard

For bidirectional sync, implement a focus-based guard to prevent feedback loops:

```
┌─────────────────┐                    ┌─────────────────┐
│ External Source │   sync via props   │ ThorgMarkdown   │
│ (e.g., VSCode   │◄──────────────────►│ Editor          │
│  TextDocument)  │   sync via callback│                 │
└─────────────────┘                    └─────────────────┘
```

### The Guard Pattern

| Active Panel | External Change | Editor User Edit |
|--------------|-----------------|------------------|
| External     | SYNC            | BLOCK            |
| Editor       | BLOCK           | SYNC             |
| Neither      | SYNC            | BLOCK            |

**How this works:**
- When user focuses external source: allow External→Editor sync, block Editor→External sync
- When user focuses editor: allow Editor→External sync, block External→Editor sync
- When nothing focused: allow External→Editor sync (external is source of truth)

### Implementation Example

```typescript
type ActivePanel = 'external' | 'editor' | null;

function MySyncedEditor() {
  const [markdown, setMarkdown] = useState('');
  const [activePanel, setActivePanel] = useState<ActivePanel>(null);

  // External -> Editor: blocked when editor is focused
  const handleExternalChange = useCallback((newMarkdown: string) => {
    if (activePanel === 'editor') return;
    setMarkdown(newMarkdown);
  }, [activePanel]);

  // Editor -> External: only when editor is explicitly focused
  const handleEditorEdit = useCallback((edit: UserEdit) => {
    if (activePanel !== 'editor') return;
    updateExternalSource(edit.outMarkdown);
    setMarkdown(edit.outMarkdown);
  }, [activePanel]);

  return (
    <div>
      <ExternalSourceView
        onFocus={() => setActivePanel('external')}
        onChange={handleExternalChange}
      />
      <div onFocus={() => setActivePanel('editor')}>
        <ThorgMarkdownEditor
          inMarkdown={markdown}
          onUserEdit={handleEditorEdit}
        />
      </div>
    </div>
  );
}
```

## Production Integration: Server-Based Sync via SSE

The production Thorg integration uses **thorg-server** as the synchronization layer rather than direct VSCode↔Webview messaging.

```
┌─────────────────┐       ┌─────────────────┐       ┌─────────────────┐
│ VSCode          │       │  thorg-server   │       │ Webview         │
│ Extension       │       │ (source of      │       │ (this library)  │
│                 │       │  truth)         │       │                 │
│  API calls ─────┼──────►│                 │◄──────┼───── API calls  │
│  SSE push  ◄────┼───────│                 │───────┼────► SSE push   │
└─────────────────┘       └─────────────────┘       └─────────────────┘
```

**Communication:**
- **Client → Server**: HTTP API calls (~5ms round trip)
- **Server → Client**: SSE (Server-Sent Events) for push updates

```typescript
// In SSE event handler (server pushes updates)
sseClient.onMessage('documentUpdate', (content: string) => {
  // Server -> Editor: apply if editor is not actively being edited
  if (!editorHasFocus) {
    setMarkdown(content);
  }
});

// In onUserEdit callback
const handleEditorEdit = (edit: UserEdit) => {
  // Editor -> Server: send via API call
  if (editorHasFocus) {
    api.updateDocument(edit.outMarkdown, edit.timestampMillis);
  }
};
```

**Benefits of server-based sync:**
- Single source of truth (server manages shared state)
- No direct VSCode↔Webview messaging required
- Synchronization logic lives server-side (easier to maintain)

## Using `timestampMillis`

The `timestampMillis` field in `UserEdit` enables:

1. **Deduplication**: Ignore duplicate events with same timestamp
2. **Ordering**: Resolve conflicts by accepting most recent edit
3. **Debugging**: Trace edit flow through the sync layer

## Best Practices

1. **Source of Truth**: Designate one side as authoritative (typically external source)
2. **Focus-Based Guards**: Use focus state as the primary loop prevention mechanism
3. **No Debouncing in Editor**: The editor handles debouncing internally
4. **Full Document Sync**: Replace entire content rather than computing diffs (simplicity > efficiency for typical document sizes)

## Internal Loop Prevention

Note: `ThorgMarkdownEditor` has internal loop prevention via an `isProgrammaticUpdate` ref. This means:
- Updates via `inMarkdown` never trigger `onUserEdit`
- User edits always trigger `onUserEdit`

The focus-based guards in the integration layer provide an additional safety net and match the production VSCode integration pattern.

## Limitations

1. **Full document sync**: No incremental updates
2. **Last writer wins**: No sophisticated conflict resolution
3. **Single instance**: Designed for one external source per editor instance
