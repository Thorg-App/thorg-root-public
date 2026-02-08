# Client Integration Guide: Markdown Editor Synchronization

This guide outlines how the VSCode client integrates with the server-side markdown synchronization feature to enable bidirectional sync between the native VSCode editor and the WYSIWYG webview editor.

## Overview

The server provides:
1. **Two API endpoints** to receive markdown changes (one per editor type)
2. **SSE streams** to push changes to the appropriate editor

The design sends **complete documents** (not incremental changes) for simplicity and robustness.

---

## API Endpoints

### Base Path
```
/vsc/api/per-view/markdown-editor
```

### POST: Change from Native Editor
```
POST /vsc/api/per-view/markdown-editor/change-from-native
```
Call this when the user edits in VSCode's native text editor.

### POST: Change from Webview Editor
```
POST /vsc/api/per-view/markdown-editor/change-from-webview
```
Call this when the user edits in the WYSIWYG webview editor.

### Request Body (same for both)
```typescript
interface MarkdownEditorChangeApiRequest {
  /** Absolute path to the markdown file */
  filePath: string;

  /** Complete markdown content (WITHOUT frontmatter) */
  markdown: string;

  /** Frontmatter as JSON string, or null if no frontmatter */
  frontmatterJson: string | null;

  /** Client timestamp when the change was made (ms since epoch) */
  timestampMillis: number;
}
```

### Response
```typescript
interface MarkdownEditorChangeApiResponse {
  status: "processed" | "dropped_as_echo" | "validation_error";
  message: string;
}
```

**Status meanings:**
- `processed`: Change was accepted, written to disk (for webview changes), and broadcast to the other editor via SSE
- `dropped_as_echo`: Change was detected as an echo of a recent update (expected behavior, not an error)
- `validation_error`: File path validation failed (e.g., outside registered vault)

---

## SSE Streams

### Subscribe to Updates

**For VSCode Extension Host** (receives changes from webview):
```
GET /vsc/sse/per-view/thorg-ext-host
```

**For Webview** (receives changes from native editor):
```
GET /vsc/sse/per-view/thorg-main-webview
```

### Event: `markdownContentChanged`

When a markdown change needs to be pushed to the client, this event is emitted.

```typescript
interface MarkdownContentChangedSseEvent {
  eventId: string;
  timestampEventCreatedMillis: number;
  eventType: "markdownContentChanged";  // SseEventTypes.MARKDOWN_CONTENT_CHANGED

  /** Absolute path to the markdown file */
  filePath: string;

  /** Complete markdown content (without frontmatter) */
  markdown: string;

  /** Frontmatter as JSON string, or null if no frontmatter */
  frontmatterJson: string | null;
}
```

---

## Integration Flows

### Flow 1: User Edits in Native VSCode Editor

```
[User edits in VSCode]
    → [Client calls POST .../change-from-native]
    → [Server processes, writes is SKIPPED (VSCode already wrote)]
    → [Server emits SSE to webview stream]
    → [Webview receives markdownContentChanged]
    → [Webview updates its editor content]
```

### Flow 2: User Edits in WYSIWYG Webview

```
[User edits in Webview]
    → [Client calls POST .../change-from-webview]
    → [Server processes, writes to disk]
    → [Server emits SSE to ext-host stream]
    → [Extension host receives markdownContentChanged]
    → [Extension host refreshes native editor from disk]
```

---

## Client Responsibilities

### 1. Native Editor → Server
When the user makes changes in VSCode's native text editor:
- Debounce changes appropriately (server handles echo detection, but reducing calls is efficient)
- Extract frontmatter and markdown separately
- Send complete document via `change-from-native` endpoint

### 2. Webview Editor → Server
When the user makes changes in the WYSIWYG editor:
- Send only **user-initiated** changes (not updates received from SSE)
- Send complete document via `change-from-webview` endpoint
- **Do NOT echo updates back** — the webview should filter out updates that came from the server

### 3. SSE → Native Editor (Extension Host)
When receiving `markdownContentChanged` on the ext-host stream:
- Check if `filePath` matches a currently open editor
- If yes, trigger VSCode to reload from disk OR apply the change directly
- VSCode handles filesystem changes well, including undo support

### 4. SSE → Webview
When receiving `markdownContentChanged` on the webview stream:
- Update the editor content with `markdown` and `frontmatterJson`
- **Do NOT send this update back to the server** (would cause echo)

---

## Echo Detection (Server-Side)

The server maintains an echo detection cache to prevent infinite loops:

1. When server receives change from Editor A → records content hash for that file
2. When server receives same content from Editor B → detects as echo, drops it
3. Cache entries expire after ~5 seconds

**Client implications:**
- `dropped_as_echo` response is normal, not an error
- Clients should NOT implement their own echo detection if server already handles it
- If implementing client-side filtering (recommended for webview), server echo detection is a safety net

---

## Important Classes & Locations

### Server Layer (thorgServer)

| Class | Path | Purpose |
|-------|------|---------|
| `MarkdownEditorChangeController` | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/` | API endpoints |
| `MarkdownContentChangedSseTranslator` | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/` | Translates events to SSE |
| `ThorgServerConstants.VSC.PerView.MarkdownEditor` | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/` | API path constants |

### Core Layer (thorgCore)

| Class | Path | Purpose |
|-------|------|---------|
| `ThorgMarkdownEditorModel` | `thorgCore/src/jvmMain/kotlin/.../kernel/itnernalApi/vsc/` | Model interface |
| `ThorgMarkdownEditorModelImpl` | `thorgCore/src/jvmMain/kotlin/.../kernel/impl/internalApi/vsc/` | Model implementation |
| `MarkdownEchoCache` | `thorgCore/src/jvmMain/kotlin/.../kernel/itnernalApi/vsc/` | Echo detection interface |
| `MarkdownChangeOrigin` | `thorgCore/src/jvmMain/kotlin/.../kernel/itnernalApi/vsc/` | Origin enum |

### Shared Layer (thorgCoreShared) — Available to JS/Client

| Class | Path | Purpose |
|-------|------|---------|
| `MarkdownEditorChange` | `thorgCoreShared/src/commonMain/.../shared/vsc/` | Wire format DTO |
| `MarkdownEditorChangeApiResponse` | `thorgCoreShared/src/commonMain/.../shared/vsc/` | API response |
| `MarkdownEditorChangeStatus` | `thorgCoreShared/src/commonMain/.../shared/vsc/` | Response status enum |
| `MarkdownContentChangedSseEvent` | `thorgCoreShared/src/commonMain/.../shared/sse/` | SSE event payload |
| `SseEventTypes` | `thorgCoreShared/src/commonMain/.../shared/sse/` | Event type constants |
| `SseStreamId` | `thorgCoreShared/src/commonMain/.../shared/sse/` | Stream ID enum |

---

## Frontmatter Handling

- Frontmatter is sent as **JSON string**, not YAML
- Server handles JSON → YAML conversion when writing to disk
- Key ordering is preserved during roundtrip

**Why JSON?** Simpler parsing on client side, and server already has YAML handling infrastructure.

---

## Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| Complete documents, not diffs | Simplicity, eliminates sync bugs |
| Server-side echo detection | Single source of truth, protects against client bugs |
| Webview writes go through server | Single writer to disk (avoids corruption) |
| Native editor writes NOT duplicated | VSCode already writes; server only broadcasts |
| Separate endpoints per origin | Cleaner API, explicit routing |

---

## Testing Considerations

- Integration tests exist: `MarkdownEditorChangeControllerIntegTest.kt`
- SSE translator tests: `MarkdownContentChangedSseTranslatorTest.kt`
- Model tests: `ThorgMarkdownEditorModelImplTest.kt`
- Echo cache tests: `MarkdownEchoCacheImplTest.kt`
