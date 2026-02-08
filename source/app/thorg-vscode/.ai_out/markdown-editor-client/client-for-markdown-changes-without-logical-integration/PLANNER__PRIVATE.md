# PLANNER Private Notes

## Analysis Summary

### Codebase Patterns Examined

1. **Sub-client Pattern:**
   - Interface: `VaultThorgServerClient.ts`, `DevThorgServerClient.ts`
   - Implementation: `impl/VaultThorgServerClientImpl.ts`, `impl/DevThorgServerClientImpl.ts`
   - Wiring: `ThorgServerClientL1Impl` constructor in `ThorgServerClientImpl.ts`

2. **SSE Pattern:**
   - Event types: `SseEventTypeValues` in `ThorgSSEClient.ts` - TypeScript literals (not using Kotlin's `string` export)
   - Event handlers: `SseEventHandlers` type - maps event type to handler function
   - Event wiring: `registerSseEvent<TEvent>()` in `sseEventWiring.ts`
   - Stream paths: `SSE_STREAM_PATHS` in `ThorgSSEClientImpl.ts`
   - Sync test: `SseEventTypeValues.test.ts` verifies TS matches Kotlin

3. **Data Types:**
   - Most request/response types defined in TypeScript in `data/` folder
   - Some types use Kotlin directly via `com.thorg.core.shared...`
   - Type aliases created for cleaner code: `type NoteInFocusSseEvent = com.thorg.core.shared.sse.NoteInFocusSseEvent;`

### Kotlin Types Available (verified from .d.ts)

From `/kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.d.ts`:

- `com.thorg.core.shared.vsc.MarkdownEditorChange` - request DTO
- `com.thorg.core.shared.vsc.MarkdownEditorChangeApiResponse` - response DTO
- `com.thorg.core.shared.vsc.MarkdownEditorChangeStatus` - enum (PROCESSED, DROPPED_AS_ECHO, VALIDATION_ERROR)
- `com.thorg.core.shared.sse.MarkdownContentChangedSseEvent` - SSE event
- `com.thorg.core.shared.sse.SseEventTypes.MARKDOWN_CONTENT_CHANGED` - event type string
- `com.thorg.core.shared.sse.SseStreamId.ThorgExtHost` - stream identifier

### Integration Test Pattern

- Located in `thorg-core-ts/src/core/thorgClient/`
- Uses `IntegFactory.integServerProvider.getServerClient()` to get client
- Uses `waitForCondition()` for SSE event assertions
- Requires `ssePolyfill` import for Node.js environment

## Decisions Made

1. **Use Kotlin types directly** - MarkdownEditorChange, MarkdownEditorChangeApiResponse, MarkdownContentChangedSseEvent all come from Kotlin. Only type aliases created.

2. **Follow sub-client pattern exactly** - MarkdownEditorThorgServerClient mirrors VaultThorgServerClient pattern

3. **API path format** - Using `vsc/api/per-view/markdown-editor/...` as specified in context (different from shorter paths like `vault/register`)

4. **EXT_HOST stream** - Path should be `/vsc/sse/per-view/thorg-ext-host` to match existing pattern

5. **No data files needed** - Since all types come from Kotlin, no new TypeScript interface files in `data/` folder needed (only SseTriggerTestEventRequest.ts needs SseStreamId type update)

## Iteration Notes

First iteration - comprehensive plan created. No prior PRIVATE.md existed.

Key uncertainties flagged:
- Server endpoint readiness
- EXT_HOST stream configuration in Kotlin

## File Reference Quick List

### To Create:
- `thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts`
- `thorg-core-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.integtest.ts`
- `thorg-core-ts/src/core/thorgClient/ThorgSSEClient.markdownContentChanged.integtest.ts`

### To Modify:
- `thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts`
- `thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts`
- `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`
- `thorg-core-shared-ts/src/core/thorgClient/index.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts`
- `thorg-core-shared-ts/src/core/thorgClient/SseEventTypeValues.test.ts`
- `thorg-core-shared-ts/src/core/thorgClient/data/SseTriggerTestEventRequest.ts`
