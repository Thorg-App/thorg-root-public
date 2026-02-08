# Client Infrastructure for Markdown Editor Sync

This document describes the TypeScript client infrastructure for integrating with the markdown editor synchronization feature. The next phase will use these client components to wire up the actual view integration.

---

## Overview

The client infrastructure provides:
1. **API Client** - `MarkdownEditorThorgServerClient` for sending markdown changes to the server
2. **SSE Event Handling** - Receiving `markdownContentChanged` events from the server
3. **Two SSE Streams** - `MAIN_WEBVIEW` (for webview) and `EXT_HOST` (for extension host/native editor)

---

## Key Components

### 1. MarkdownEditorThorgServerClient

**Interface Location:** `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts`

**Methods:**
```typescript
interface MarkdownEditorThorgServerClient {
  /** Send change from VSCode's native text editor. Server broadcasts to webview via SSE. */
  sendChangeFromNative(change: MarkdownEditorChange): Promise<MarkdownEditorChangeApiResponse>;

  /** Send change from WYSIWYG webview editor. Server writes to disk and broadcasts to native. */
  sendChangeFromWebview(change: MarkdownEditorChange): Promise<MarkdownEditorChangeApiResponse>;
}
```

**Access via:**
```typescript
const client = await thorgClientProvider.getClient();
const markdownClient = client.markdownEditorClient;
```

### 2. Request/Response Types (from Kotlin)

All types come from `@thorg/kotlin-core-shared`:

```typescript
// Request DTO
interface MarkdownEditorChange {
  filePath: string;           // Absolute path to the markdown file
  markdown: string;           // Markdown content (WITHOUT frontmatter)
  frontmatterJson: string | null;  // Frontmatter as JSON, or null
  timestampMillis: number;    // Client timestamp (ms since epoch)
}

// Response DTO
interface MarkdownEditorChangeApiResponse {
  status: MarkdownEditorChangeStatus;  // 'PROCESSED' | 'DROPPED_AS_ECHO' | 'VALIDATION_ERROR'
  message: string;
}
```

### 3. SSE Event for Markdown Changes

**Event Type:** `markdownContentChanged`

**Event Payload (from Kotlin):**
```typescript
interface MarkdownContentChangedSseEvent {
  eventId: SseEventId;
  timestampEventCreatedMillis: number;
  filePath: string;
  markdown: string;
  frontmatterJson: string | null;
  eventType: string;  // Always 'markdownContentChanged'
}
```

### 4. SSE Stream Paths

```typescript
// For extension host (receives changes from webview)
SSE_STREAM_PATHS.EXT_HOST = '/vsc/sse/per-view/thorg-ext-host'

// For webview (receives changes from native editor)
SSE_STREAM_PATHS.MAIN_WEBVIEW = '/vsc/sse/per-view/thorg-main-webview'
```

---

## Integration Patterns

### Pattern 1: Native Editor -> Server -> Webview

When user edits in VSCode's native markdown editor:

```typescript
// 1. Detect document change in VSCode native editor
// 2. Send to server
const response = await client.markdownEditorClient.sendChangeFromNative({
  filePath: document.uri.fsPath,
  markdown: extractMarkdownBody(document.getText()),
  frontmatterJson: extractFrontmatterAsJson(document.getText()),
  timestampMillis: Date.now(),
});

// 3. Server broadcasts via SSE to webview (handled by webview's SSE connection)
```

### Pattern 2: Webview -> Server -> Native Editor

When user edits in WYSIWYG webview:

```typescript
// 1. Webview sends change to server
const response = await client.markdownEditorClient.sendChangeFromWebview({
  filePath: currentFilePath,
  markdown: wysiwygContent,
  frontmatterJson: frontmatter ? JSON.stringify(frontmatter) : null,
  timestampMillis: Date.now(),
});

// 2. Server writes to disk AND broadcasts via SSE to ext-host
// 3. Extension host receives SSE event (handled by ext-host's SSE connection)
```

### Pattern 3: Listening for SSE Events

**In Extension Host (native editor side):**
```typescript
const connection = client.sseClient.connectToExtHostStream({
  [SseEventTypeValues.MARKDOWN_CONTENT_CHANGED]: (event: MarkdownContentChangedSseEvent) => {
    // Webview made a change -> server wrote to disk -> need to refresh native editor
    // VSCode will auto-detect file change, or you can explicitly reload
    console.log('Received change for:', event.filePath);
  },
});

// Later: connection.close() when done
```

**In Webview:**
```typescript
const connection = client.sseClient.connectToMainWebviewStream({
  [SseEventTypeValues.MARKDOWN_CONTENT_CHANGED]: (event: MarkdownContentChangedSseEvent) => {
    // Native editor made a change -> update WYSIWYG editor content
    // IMPORTANT: Do NOT echo this back to server
    updateEditorContent(event.markdown, event.frontmatterJson);
  },
});
```

---

## Response Status Handling

```typescript
const response = await client.markdownEditorClient.sendChangeFromNative(change);

switch (response.status.name) {
  case 'PROCESSED':
    // Change accepted, will be broadcast via SSE
    break;
  case 'DROPPED_AS_ECHO':
    // This was an echo of a recent change - expected, not an error
    // Server detected this to prevent infinite loops
    break;
  case 'VALIDATION_ERROR':
    // File path validation failed (e.g., outside registered vault)
    console.error('Validation failed:', response.message);
    break;
}
```

---

## Important Notes for Integration

1. **Echo Prevention**: The server has echo detection built-in, but the webview should also avoid sending back changes it just received via SSE.

2. **Frontmatter Format**: Always send frontmatter as JSON string (server handles JSON -> YAML conversion).

3. **Complete Documents**: Send the entire markdown content each time, not incremental diffs.

4. **Two Endpoints, Same Logic**: Both `sendChangeFromNative` and `sendChangeFromWebview` have identical request/response structures. The difference is server-side:
   - Native changes: Server does NOT write (VSCode already wrote), only broadcasts
   - Webview changes: Server DOES write to disk, then broadcasts

5. **Imports**: All types are exported from `thorg-core-shared-ts`:
   ```typescript
   import {
     MarkdownEditorThorgServerClient,
     MarkdownEditorChange,
     MarkdownEditorChangeApiResponse,
     MarkdownContentChangedSseEvent,
     SseEventTypeValues,
     SSE_STREAM_PATHS,
   } from 'thorg-core-shared-ts';
   ```

---

## Files Created/Modified

| Component | File |
|-----------|------|
| Interface | `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts` |
| Implementation | `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts` |
| SSE Types | `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts` |
| SSE Wiring | `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts` |
| SSE Impl | `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts` |
| Main Client | `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` |

---

## Next Steps for View Integration

1. **Native Editor Side**: Set up document change listener in VSCode, call `sendChangeFromNative()`, connect to `EXT_HOST` SSE stream
2. **Webview Side**: Wire WYSIWYG editor changes to `sendChangeFromWebview()`, connect to `MAIN_WEBVIEW` SSE stream
3. **Echo Prevention in Webview**: Track last received event to avoid echoing back
