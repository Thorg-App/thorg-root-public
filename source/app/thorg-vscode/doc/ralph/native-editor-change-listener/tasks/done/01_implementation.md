# Phase 01: Implementation

## Objective
Implement the `ActiveMarkdownNativeEditorChangeListener` that sends debounced document changes from the native VSCode editor to the thorg-server via `sendChangeFromNative`.

## Prerequisites
- None (first phase)

## Scope
### In Scope
- `ActiveMarkdownNativeEditorChangeListener` class managing VSCode subscriptions
- `ActiveMarkdownNativeEditorChangeHandler` interface
- `SendToServerMarkdownNativeEditorChangeHandler` implementation
- Debounce logic (300ms)
- Flush-on-switch behavior
- Registration in `Initializer.ts`
- Unit tests for listener and handler

### Out of Scope
- Integration tests with actual server (existing server tests cover the API)
- Webview-side handling (already exists)

## Implementation Guidance

### Directory Structure
```
src/vscode/listener/ActiveMarkdownNativeEditorChangeListener/
├── ActiveMarkdownNativeEditorChangeListener.ts
├── ActiveMarkdownNativeEditorChangeHandler.ts
├── impl/
│   └── SendToServerMarkdownNativeEditorChangeHandler.ts
├── ActiveMarkdownNativeEditorChangeListener.test.ts
└── index.ts
```

### Key Patterns to Follow
Reference existing listeners for patterns:
- `src/vscode/listener/FocusNoteChangeListener/` - Listener-Handler separation
- `src/vscode/listener/ActiveEditorInteractionListener/` - Debouncing, active editor tracking

### VSCode Events to Subscribe
1. `vscode.workspace.onDidChangeTextDocument` - Content changes
2. `vscode.window.onDidChangeActiveTextEditor` - Editor switching (for flush)

### Debounce Implementation
Use existing `throttleDiscardingAsync` or implement simple debounce:
```typescript
// Pseudo-code
private debounceTimer: NodeJS.Timeout | null = null;
private pendingChange: { filePath: string; content: string } | null = null;

private scheduleChange(filePath: string, content: string): void {
  this.pendingChange = { filePath, content };
  if (this.debounceTimer) {
    clearTimeout(this.debounceTimer);
  }
  this.debounceTimer = setTimeout(() => this.flushPendingChange(), 300);
}

private flushPendingChange(): void {
  if (this.pendingChange) {
    this.handler.handleChange(this.pendingChange.filePath, this.pendingChange.content, Date.now());
    this.pendingChange = null;
  }
  if (this.debounceTimer) {
    clearTimeout(this.debounceTimer);
    this.debounceTimer = null;
  }
}
```

### Handler Interface
```typescript
export interface ActiveMarkdownNativeEditorChangeHandler extends Disposable {
  handleChange(filePath: string, fullDocument: string, timestampMillis: number): Promise<void>;
}
```

### Server Call
```typescript
const client = await this.thorgClientProvider.getClient();
await client.activeMarkdownEditorClient.sendChangeFromNative({
  filePath,
  fullDocument,
  timestampMillis,
});
```

### Registration in Initializer.ts
Add to `registerServerDependentCommands()` (around line 550-610 where other listeners are registered):
```typescript
this.activeMarkdownNativeEditorChangeListener = new ActiveMarkdownNativeEditorChangeListener(
  new SendToServerMarkdownNativeEditorChangeHandler(this.thorgClientProvider, this.outFactory),
  this.outFactory
);
```

Add cleanup in `deactivate()`:
```typescript
if (this.activeMarkdownNativeEditorChangeListener) {
  this.activeMarkdownNativeEditorChangeListener.dispose();
}
```

### File Filtering
Only process `.md` files:
```typescript
private isMarkdownFile(document: vscode.TextDocument): boolean {
  return document.uri.fsPath.endsWith('.md');
}
```

### Active Editor Check
Only process changes to the currently active editor:
```typescript
private handleDocumentChange(event: vscode.TextDocumentChangeEvent): void {
  const activeEditor = vscode.window.activeTextEditor;
  if (!activeEditor || activeEditor.document !== event.document) {
    return; // Not the active editor
  }
  if (!this.isMarkdownFile(event.document)) {
    return; // Not markdown
  }
  this.scheduleChange(event.document.uri.fsPath, event.document.getText());
}
```

### Error Handling
Fire-and-forget pattern - catch errors but don't propagate:
```typescript
async handleChange(...): Promise<void> {
  try {
    const client = await this.thorgClientProvider.getClient();
    await client.activeMarkdownEditorClient.sendChangeFromNative({...});
    // Don't log success - fire and forget
  } catch (error) {
    // Log error but don't throw - fire and forget
    this.out.errorNoWaiting('send_change_from_native_failed', new ValError(error));
  }
}
```

## Acceptance Criteria
- [x] Listener subscribes to `onDidChangeTextDocument` and `onDidChangeActiveTextEditor`
- [x] Changes are debounced for 300ms before sending
- [x] Pending changes are flushed when switching editors
- [x] Only `.md` files in the active editor trigger sends
- [x] Handler calls `sendChangeFromNative` with correct request structure
- [x] Listener implements `Disposable` and cleans up subscriptions
- [x] Registration added to `Initializer.ts`
- [x] Cleanup added to `Initializer.deactivate()`
- [x] Unit tests cover: debouncing, flush-on-switch, non-markdown filtering
- [x] `./compile.sh` passes

## Notes
- The server API already exists and is tested - focus is on client-side wiring
- Follow existing listener patterns closely for consistency
- Keep handler logic minimal - it's just a pass-through to the server
