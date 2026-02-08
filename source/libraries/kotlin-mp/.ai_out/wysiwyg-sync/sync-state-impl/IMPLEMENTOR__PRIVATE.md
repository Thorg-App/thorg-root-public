# IMPLEMENTOR PRIVATE - State for Next Iteration

## Implementation Status

All phases (1-6) complete. Server-side WYSIWYG markdown sync is fully implemented.

## Key Implementation Details

### Phase 4: SSE Event Translation

**File:** `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslator.kt`

- Implements `SseEventTranslator<MarkdownContentChangedEvent>`
- Annotated with `@Singleton` for automatic discovery by `SseInternalEventBridge`
- Routing logic:
  - `NativeEditor` origin -> `ThorgMainWebview` stream
  - `WebviewEditor` origin -> `ThorgExtHost` stream

### Phase 5: HTTP Controller

**Path Constants:** `ThorgServerConstants.VSC.PerView.MarkdownEditor`
- Base PATH: `/vsc/api/per-view/markdown-editor`
- Suffix.CHANGE_FROM_NATIVE: `/change-from-native`
- Suffix.CHANGE_FROM_WEBVIEW: `/change-from-webview`

**Controller Pattern:**
- Single `MarkdownEditorChangeController` with two endpoint methods
- Both call private `handleChange(request, origin)` method (DRY)
- Uses `withRequestContext(out)` pattern for request logging

**Request/Response:**
- `MarkdownEditorChangeApiRequest`: filePath, markdown, frontmatterJson, timestampMillis
- `MarkdownEditorChangeApiResponse`: status ("processed", "dropped_as_echo", "validation_error"), message

### Phase 6: Wiring

Automatic via Micronaut DI:
- `MarkdownContentChangedSseTranslator` is `@Singleton`
- `SseInternalEventBridge` constructor injects `List<SseEventTranslator<*>>`
- No manual registration needed

## Full File List (Phases 4-6)

### Created
1. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslator.kt`
2. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/vsc/MarkdownEditorChangeApiRequest.kt`
3. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponse.kt`
4. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeController.kt`
5. `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslatorTest.kt`
6. `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeControllerIntegTest.kt`

### Modified
1. `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`
   - Added `VSC.PerView.MarkdownEditor` object with PATH and Suffix constants

## Previous Phases Summary

### Echo Cache Key Format (Phase 2)
- Cache key is a data class: `EchoCacheKey(filePath: String, contentHash: String)`
- Content hash = MD5 of `"$markdown|$frontmatterJson"` or just `markdown` if no frontmatter

### JSON to YAML Conversion (Phase 3)
- `ThorgMarkdownEditorModelImpl` contains `jsonElementToYamlMap()` and `jsonElementToYamlElement()` methods
- These convert `kotlinx.serialization.json.JsonElement` to `InternalYamlMap`/`InternalYamlElement`
- Used when writing frontmatter back to file

### Event Flow (Phase 3)
1. Change comes in via `handleChangeFromNativeEditor()` or `handleChangeFromWebview()`
2. Path validated against registered vaults
3. Content hash computed and checked against echo cache
4. If not echo: write to file, call `ManualFileChangesEventEmitter.emitFilesModified()` for re-indexing
5. Emit `MarkdownContentChangedEvent` for SSE broadcast
6. Event has `origin` field indicating which editor sent the change

### Dependencies Injected to ThorgMarkdownEditorModelImpl (Phase 3)
- `echoCache: MarkdownEchoCache`
- `vaultRegistry: VaultRegistry`
- `eventEmitter: EventEmitter`
- `manualFileChangesEventEmitter: ManualFileChangesEventEmitter`
- `outFactory: OutFactory`

### Wiring Location (Phase 3)
- `ThorgKernelBuilder.kt` creates:
  - `MarkdownEchoCacheImpl(MarkdownEchoDuration.DEFAULT)`
  - `ThorgMarkdownEditorModelImpl(...)`
  - `VSCInternalAPIImpl(markdownEditor = ...)`
- Passed to `KernelInternalAPIImpl` constructor

## Testing Notes

- `MarkdownEchoCacheImplTest` - Echo detection logic
- `ThorgMarkdownEditorModelImplTest` - Model implementation with mocks
- `MarkdownContentChangedSseTranslatorTest` - SSE translator routing
- `MarkdownEditorChangeControllerIntegTest` - Full integration test

## Potential Future Improvements

1. Add metrics/counters for echo drops vs processed changes
2. Consider making echo duration configurable at runtime
3. Add rate limiting for change events
4. Add timestamp-based staleness check (deferred from V1 per plan)
5. Server-side frontmatter field updates (deferred to V2)
