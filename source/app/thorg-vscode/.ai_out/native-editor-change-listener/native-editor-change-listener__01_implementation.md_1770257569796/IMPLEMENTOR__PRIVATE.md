# IMPLEMENTOR PRIVATE - ActiveMarkdownNativeEditorChangeListener

## Internal Implementation Notes

### Pattern Reference Files

- `src/vscode/listener/FocusNoteChangeListener/` - Listener-Handler separation pattern
- `src/vscode/listener/ActiveEditorInteractionListener/` - Event subscription patterns
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts` - Client interface

### Kotlin Type Workaround

The `MarkdownNativeEditorChangeApiRequest` type is aliased from Kotlin:
```typescript
type MarkdownNativeEditorChangeApiRequest =
  com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest;
```

Kotlin data classes include additional methods (copy, hashCode, equals) that aren't present on plain JS objects. The workaround is to use type assertion:
```typescript
const request = {
  filePath,
  fullDocument,
  timestampMillis,
} as unknown as MarkdownNativeEditorChangeApiRequest;
```

This is safe because `postCallWithRequest` just JSON-serializes the object.

### Test Mock Setup

VSCode mock pattern used:
```typescript
vi.mock('vscode', () => ({
  workspace: { onDidChangeTextDocument: vi.fn() },
  window: {
    onDidChangeActiveTextEditor: vi.fn(),
    activeTextEditor: undefined,
  },
}));
```

Test callbacks are captured during mock setup to trigger events manually.

### Debounce Implementation

Simple pattern without external dependencies:
```typescript
private debounceTimer: ReturnType<typeof setTimeout> | null = null;

private scheduleChange(...): void {
  if (this.debounceTimer) clearTimeout(this.debounceTimer);
  this.debounceTimer = setTimeout(() => this.flushPendingChange(), DEBOUNCE_DELAY_MS);
}
```

### Files Modified

1. `src/vscode/listener/index.ts` - Line 2 added export
2. `src/vscode/startup/Initializer.ts`:
   - Line 73-78: Added imports
   - Line 142: Added field declaration
   - Line 597-600: Added instantiation
   - Line 731-734: Added cleanup in deactivate()

### Future Iterations

If echo detection is needed (to prevent sending back changes that originated from the server), consider:
1. Tracking last received server timestamp
2. Skipping sends for changes within a small window after receiving server update
3. Or using a sequence number approach

Current implementation does NOT have echo detection - the server should handle dropped-as-echo status.
