# DRY Analysis: Markdown Editor Client Implementation

## Summary

**Result: NO actionable DRY violations found.**

The markdown editor client implementation follows existing codebase patterns and does not introduce knowledge duplication.

---

## Analysis Details

### Files Analyzed

**New Files:**
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts`

**Modified Files:**
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
- `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`

---

## Potential Concerns Evaluated

### 1. API Path Strings - NOT a Violation

**Observation:** The implementation uses hardcoded API path strings in `MarkdownEditorThorgServerClientImpl.ts`:
```typescript
'vsc/api/per-view/markdown-editor/change-from-native'
'vsc/api/per-view/markdown-editor/change-from-webview'
```

**Analysis:** This follows the existing codebase pattern. All other client implementations use the same approach:

- `VaultThorgServerClientImpl.ts`: `'vault/register'`, `'vault/deregister'`, etc.
- `DevThorgServerClientImpl.ts`: `'dev/benchmark-turnaround'`, `'dev/sse-trigger-test-event'`
- `ThorgServerClientImpl.ts`: `'notes/get/by-path'`, `'admin/shutdown'`, etc.

**Conclusion:** Extracting these to constants would be a **different knowledge** than the Kotlin server constants. The TypeScript paths are consumer-facing while Kotlin defines them server-side. They serve different purposes:
- Kotlin: Defines the canonical path structure with composition (e.g., `${PerView.PATH}/markdown-editor`)
- TypeScript: Uses the fully resolved path for HTTP calls

Changing one would require changing the other, but this is **intentional coupling** at the API contract boundary, not knowledge duplication. The codebase intentionally does not centralize these strings to avoid creating a false sense of type safety (a changed constant would compile but fail at runtime).

### 2. SSE Event Type Values - Documented Exception

**Observation:** `SseEventTypeValues` in `ThorgSSEClient.ts` duplicates Kotlin's `SseEventTypes`.

**Analysis:** This duplication is:
1. **Already documented** with a comment explaining WHY it exists
2. **Already tested** via `SseEventTypeValues.test.ts` to verify sync with Kotlin
3. **Necessary** because Kotlin/JS exports constants as `string` type, not TypeScript literal types

The new `MARKDOWN_CONTENT_CHANGED` event type correctly follows this established pattern.

### 3. SSE Event Registration Pattern - Properly DRY

**Observation:** The `sseEventWiring.ts` uses `registerSseEvent<TEvent>()` helper.

**Analysis:** This was already refactored to eliminate the pattern of:
```typescript
eventSource.addEventListener(eventType, (msg) => {
  try {
    // parse, log, call handler
  } catch { /* log error */ }
});
```

The new `MARKDOWN_CONTENT_CHANGED` event registration correctly uses this abstraction:
```typescript
registerSseEvent<MarkdownContentChangedSseEvent>(eventSource, out, {
  eventType: SseEventTypeValues.MARKDOWN_CONTENT_CHANGED,
  eventDescription: 'Received markdownContentChanged event',
  logLevel: 'debug',
  onEvent: (event) => handlers[SseEventTypeValues.MARKDOWN_CONTENT_CHANGED]?.(event),
});
```

### 4. Type Re-exports - Intentional Pattern

**Observation:** Types are re-exported from Kotlin and from interface files.

**Analysis:** This is an intentional pattern to:
1. Provide a clean import path for consumers
2. Hide Kotlin/JS implementation details
3. Allow future migration without changing consumer imports

---

## Verification

No code changes were made. The implementation is DRY-compliant.

---

## Recommendations (Future Improvements, Not Required)

None at this time. The implementation follows established patterns appropriately.
