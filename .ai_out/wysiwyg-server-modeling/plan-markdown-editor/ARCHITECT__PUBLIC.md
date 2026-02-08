# ARCHITECT Analysis: WYSIWYG Server Modeling -- Markdown Content Serialization

## Iteration Round: 2 (Addressing ARCHITECTURE_REVIEWER Feedback)

### Reviewer Feedback Responses

| Item | Type | Verdict | Summary |
|------|------|---------|---------|
| MC-1 (Webview Initial Load) | BLOCKING | **ACCEPT** | Added as OQ-11. Fundamental architectural gap -- the design only covers push (SSE) updates, not initial pull or reconnection recovery. |
| MC-5 (YamlConversion Inaccuracy) | MAJOR | **ACCEPT** | Corrected OQ-2.2. `YamlConversion.toSerdeableYamlMap()` exists at `thorgServer/.../data/yaml/YamlConversion.kt`. My statement "no existing YAML-to-JSON serialization path" was wrong. |
| MC-2 (Re-index Cascading) | MAJOR | **ACCEPT** | Investigated the full event chain. Documented findings as OQ-12. No hidden feedback loop exists today, but the new VSCModel must be designed to avoid creating one. |
| S-1 (PARETO Simplification) | MINOR | **ACCEPT** | Added as a PARETO recommendation (OQ-13). Deferring WYSIWYG frontmatter *editing* to a later iteration would significantly reduce scope. |

---

## Architecture Summary

The design proposes a **thin-client / server-model architecture** for bidirectional synchronization between two editors:

1. **VSCNativeEditor** -- the raw markdown editor in VSCode (not Thorg-owned)
2. **ThorgWysiwyg** -- Thorg's WYSIWYG editor running inside its webview

The server (Kotlin/Micronaut) hosts the **model layer** (`VSCModel` with sub-models `NativeVSCModel` and `ThorgMainWebviewModel`) that:

- Receives full note content (frontmatter + markdown) via REST APIs
- Detects and drops **echo updates** (bounce-backs of content we ourselves sent) via a 5-second expiring cache
- Writes content to disk via existing `NoteMutator`
- Pushes updates to the webview via existing SSE infrastructure
- Drops stale/out-of-order events using timestamp comparison

The key design principle is: **"the message is the document"** -- full note content (frontmatter + markdown body) is sent on every change, allowing the server to reconstruct the entire note from any single message.

---

## Open Questions -- Priority Tier 1 (Block Design)

### OQ-1: Wire Format for Full Content (CRITICAL)

**Gap**: The design says "send full content with path" but never defines the wire format.

**Specific questions:**

1. **Inbound (Client -> Server REST):** Is the entire note content (frontmatter YAML + markdown body) sent as a single raw string? Or is it a JSON object with separated fields (e.g., `{ filePath: string, entireContent: string }`)? Given the principle "the message is the document," a single raw string seems implied, but the API request DTO is undefined.

2. **Outbound (Server -> Client SSE):** The doc explicitly states: "From server to ThorgMainWebview SSE event should contain separated markdownContent, and Frontmatter parsed as JSON." This means the SSE event carries **two fields**: `markdownContent: string` and `frontmatter: object` (JSON). But then the echo detection needs to compare what the server received (raw full content) with what the server sent (separated fields). This asymmetry must be handled explicitly.

**#QUESTION_FOR_HUMAN:** What is the exact shape of the inbound REST request body? Is it `{ filePath: string, entireContent: string }` (raw single string) or `{ filePath: string, markdownContent: string, frontmatter: object }` (pre-separated)?

### OQ-11: Webview Initial Content Load and SSE Reconnection (CRITICAL) -- NEW from MC-1

**Gap**: The design document only specifies the **push (SSE) path** for content updates. It does not address:

1. **First open**: How does the webview get the note's content when it first opens on a file? SSE only delivers updates *after* the subscription is established. If no edit has happened yet, the webview has no content.

2. **SSE reconnection**: If the SSE connection drops (e.g., server restart, network hiccup), the webview needs to recover the current content. The SSE stream has no replay mechanism for missed events.

Without a pull mechanism, the webview is blind until the first edit triggers a push.

**Possible solutions** (in order of simplicity):

- **Option A (Simplest):** Add a REST endpoint `GET /vsc/api/per-view/thorg-main-webview/note-content?filePath=...` that returns the current note's content (same shape as the SSE event: `markdownContent` + `frontmatter`). The webview calls this on first open and on SSE reconnection.
- **Option B:** Send an initial SSE event immediately upon subscription with the current note's content. This couples content delivery to the SSE lifecycle.

Option A is recommended -- it is the simplest, keeps pull and push concerns separate, and aligns with existing patterns (the webview already makes REST calls for other data).

**#QUESTION_FOR_HUMAN:** Is there an existing mechanism for the webview to fetch the current note's content on demand, or does a new REST endpoint need to be designed for initial load? Option A (new REST endpoint) is recommended.

### OQ-5: NoteMutator Integration -- Splitting Full Content for Write

**Gap**: The existing `NoteMutator.updateNoteContentAndWriteToFile(note: Note, newMarkdownContent: String)` takes a `Note` object and markdown-only content. But the new flow receives full content (frontmatter + markdown).

**Flow that needs to happen:**

1. Receive full content string from client
2. Split into frontmatter YAML + markdown body (using `FrontMatterProcessor`)
3. Look up the `Note` object by file path
4. Update the note's in-memory state (both frontmatter and markdown)
5. Write to file

**Specific questions:**

1. **Can we use `updateNoteContentAndWriteToFile`?** This method only updates markdown content, not frontmatter. If the user edits frontmatter in the raw editor (which they can), we need to update both. The existing method calls `note.setMarkdownContentRawInMemory(newMarkdownContent)` but there is no equivalent `setFrontMatterInMemory(...)` on the `Note` interface.

2. **Alternative: Direct file write?** Since we have the full content, we could bypass `NoteMutator.updateNoteContentAndWriteToFile` and instead write the full content directly to the file, then trigger re-index. But this sidesteps the `NoteMutator` abstraction and its event handling.

3. **Do we need a new `NoteMutator` method?** Something like `updateFullNoteContentAndWriteToFile(note: Note, newFullContent: String)` or `updateNoteFromRawContent(filePath: FilePath, rawContent: String)` that handles the split internally.

**Note**: If frontmatter editing via WYSIWYG is deferred (see OQ-13/S-1), the existing `updateNoteContentAndWriteToFile` may suffice for V1 since the native editor path would use direct file write + re-index.

**#QUESTION_FOR_HUMAN:** Should we extend `NoteMutator` with a new method that accepts full raw content (frontmatter + markdown), or is updating only the markdown portion sufficient for the first iteration (deferring frontmatter editing to later)?

### OQ-13: PARETO Simplification -- Defer WYSIWYG Frontmatter Editing (NEW from S-1)

**Recommendation**: Consider deferring frontmatter *editing* via the WYSIWYG editor to a later iteration. Frontmatter *display* (read-only) in the WYSIWYG could still be supported.

**Why this matters**: A significant portion of the design's complexity comes from the WYSIWYG frontmatter editing path:
- YAML -> JSON -> YAML round-trip lossiness (PI-1: block scalars, comments, quoting, numeric strings)
- `SerdeableYamlMap` type-coercion concerns (`convertLiteralValue` converts `"true"` to `Boolean(true)`, `"1.0"` to `Number(1.0)`)
- Needing a new `NoteMutator` method for full-content writes
- Complex echo detection when inbound and outbound formats differ

**If deferred**, the V1 simplifies to:
- **Inbound from native editor:** Full content string -> write to file directly -> re-index -> SSE push to webview
- **Inbound from WYSIWYG:** Markdown-only content string -> `updateNoteContentAndWriteToFile` (existing method) -> re-index
- **SSE outbound:** `markdownContent: string` + `frontmatter: SerdeableYamlMap` (read-only display)
- **Echo detection:** Compare full raw strings (byte-for-byte, from disk write)

This delivers 80% of the value (bidirectional markdown synchronization) at roughly 50% of the implementation cost.

**#QUESTION_FOR_HUMAN:** Is frontmatter editing via the WYSIWYG editor required for V1, or can it be deferred? Deferring would significantly reduce implementation complexity while delivering the core markdown synchronization value.

---

## Open Questions -- Priority Tier 2 (Inform Implementation)

### OQ-3: Echo Detection -- Content Comparison Semantics

**Gap**: The design mentions a 5-second cache with "content we sent" but does not define comparison semantics.

**Specific questions:**

1. **By-value or by-hash?** For files up to 50KB (the benchmark size), string equality is fast. But is the comparison on the **entire raw content** or on the **markdown body only** (ignoring frontmatter since it may be re-serialized with different ordering)?

2. **What exactly is cached?** When `ThorgMainWebviewModel` sends an update to the file system and SSE, it caches "sent content." But the SSE event contains separated `markdownContent + frontmatter JSON`, while the file system gets the rejoined raw content. Which representation is cached for echo detection? The raw content written to disk seems correct since that is what the native editor will echo back.

3. **Rapid edits within the window:** If the user types rapidly in the WYSIWYG editor, multiple updates arrive within 5 seconds. Each update replaces the cached content. If an echo of update N-1 arrives AFTER update N was cached, it will NOT match (good -- it won't be treated as echo). But what if update N's echo arrives while update N+1's content is cached? That echo would not be suppressed. Is this acceptable? The doc's CALLOUT concern partially addresses this for retries but not for sequential rapid edits.

**#QUESTION_FOR_HUMAN:** Should the echo cache store a **set** of recently-sent content strings (within the window) rather than just the **last** one? This would handle rapid sequential edits more robustly, at the cost of slightly more memory.

### OQ-8: API Request/Response DTOs -- Shapes Needed

**Gap**: No DTOs are defined in the design doc. Based on existing patterns (e.g., `CreateNoteApiRequest` with `@Serdeable`), we need:

**Inbound (from ext-host native editor):**
```
POST /vsc/api/per-view/thorg-ext-host/change-in-native-md-editor
Body: { filePath: string, entireContent: string }
Response: 200 OK (acknowledgement) or error
```

**Inbound (from webview WYSIWYG editor):**
```
POST /vsc/api/per-view/thorg-main-webview/change-in-editor  (?)
Body: { filePath: string, entireContent: string }
Response: 200 OK (acknowledgement) or error
```

**Outbound SSE event (to webview):**
```
event: noteContentUpdated
data: { eventId: ..., filePath: string, markdownContent: string, frontmatter: {...} }
```

**Outbound SSE event (to ext-host):**
```
event: refreshFileFromFileSystem (?)
data: { eventId: ..., filePath: string }
```

**#QUESTION_FOR_HUMAN:** Is the second SSE event type (to ext-host telling it to refresh from filesystem) needed, or does the NativeVSCModel communicate to the ext-host through a different mechanism (e.g., a direct response or callback)?

### OQ-12: Re-index Event Cascading -- No Hidden Feedback Loop (NEW from MC-2)

**Investigation result**: I traced the full event chain from `NoteMutator.TRIGGER_POST_MUTATION` through the system.

**The chain is:**
1. `NoteMutatorImpl.updateNoteContentAndWriteToFile()` calls `eventStrategyHandler.handleWrittenNotes()`
2. `MutatorEventStrategyHandler` calls `ManualFileChangesEventEmitter.emitFilesModified(filePaths)`
3. `ManualFileChangesEventEmitter` enqueues `IndexChangeRequestEvent` via `EventEmitter`
4. `IndexChangeRequestEventListener` picks up the event and adds it to `FileChangeStagingArea`
5. `BackgroundFileChangeProcessorCoroutine` flushes the staging area and calls `FileChangeEventProcessorL1.process()`
6. `FileChangeEventProcessorL1` delegates to `FileChangeEventProcessorL0` which updates internal indexes (pathToNoteMap, searchIndex, noteNameIndex, noteIdIndex, markdownResolutionProcessor)
7. `FileChangeEventProcessorL0` emits `StagedEntryProcessedEvent` back to the EventSystem
8. `StagedEntryProcessedEvent` is currently only consumed by `SingleFileProcessedAwaiter` (a utility awaiter for tests/blocking waits), NOT by any model or SSE layer.

**Conclusion**: There is **no hidden feedback loop today**. The re-index pipeline terminates at index updates within thorgCore and does not propagate events to the server/SSE layer or to any VSCModel.

**However**, when implementing `VSCModel`, care must be taken:
- `VSCModel` must **NOT** subscribe to `EventType.StagedEntryProcessed` or `EventType.IndexChangeRequest` events for its own content update state management. Doing so would create a feedback loop: `VSCModel writes file` -> `re-index` -> `StagedEntryProcessed` -> `VSCModel receives event` -> potential re-trigger.
- If `VSCModel` needs to know when re-indexing completes (e.g., to confirm the note's in-memory state is fresh), it should use `SingleFileProcessedAwaiter` as a one-shot awaiter, not a persistent listener.

**Design recommendation**: Document this constraint explicitly in the `VSCModel` class contract: "VSCModel does not subscribe to kernel file-change events. Content updates flow exclusively through its REST API inputs and SSE outputs."

---

## Open Questions -- Priority Tier 3 (Straightforward Recommendations, No Human Input Needed)

### OQ-2: Frontmatter Parsing -- Who, Where, What Library

**Gap**: The design says the server splits and parses frontmatter. The codebase already has `FrontMatterProcessor` for splitting and parsing.

**Specific questions:**

1. **Reuse of `FrontMatterProcessor`:** The existing `FrontMatterProcessor.splitParseFrontMatter(noteEntireContentRaw, fileForLoggingPurposes)` takes the raw note text and a `File` for logging. In the new flow, we receive content over the wire -- there is no `File` object yet (we have a file **path**, not a `File` that necessarily exists or matches). **Resolution**: Minor adaptation -- add an overload that takes a file path string for logging. Implementation detail, not a design question.

2. **YAML to JSON conversion for SSE:** ~~There is no existing YAML-to-JSON serialization path. This needs to be built.~~ **CORRECTION (per MC-5):** The codebase **already has** `YamlConversion.toSerdeableYamlMap()` at `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/yaml/YamlConversion.kt`. This converts `InternalYamlMap` to `SerdeableYamlMap`, which is annotated `@Serdeable` and serializes to JSON via Micronaut. The conversion path exists; what is needed is to wire it into the new SSE event's frontmatter field.

   **Note on type coercion**: `YamlConversion.convertLiteralValue()` converts `"true"`/`"false"` to `SerdeableYamlValue.Boolean` and numeric-looking strings to `SerdeableYamlValue.Number(double)`. This means round-tripping will lose type distinctions (e.g., `"1.0"` becomes `1.0`). The design document already accepts ordering changes; this additional lossiness should also be acknowledged.

3. **Round-trip fidelity for unknown fields:** `NoteFrontmatter` on the TS side uses `[key: string]: unknown` to carry arbitrary fields. The Kotlin `FrontMatter` wraps `InternalYamlMap` which preserves all fields. But when serializing YAML -> JSON -> (edit in webview) -> JSON -> YAML, field ordering will change (as the doc acknowledges). Additional fidelity concerns:
   - Multi-line YAML values (block scalars `|`, `>`) become single-line strings
   - YAML comments are lost (SnakeYAML does not preserve comments)
   - YAML anchors/aliases will be expanded
   - Numeric-like strings (e.g., `"1.0"`) may lose their quoting when round-tripped through JSON

**Recommendation for SSE frontmatter field type**: Use `SerdeableYamlMap` directly. The SSE event data class would have `val frontmatter: SerdeableYamlMap`.

### OQ-4: Staleness Detection -- Timestamp

**Recommendation (no human input needed):** Use server-generated timestamps (assigned upon request receipt). This is simpler and avoids any theoretical clock concerns. The server is the single clock source. Comparison: strictly `<` (drop if incoming timestamp is older than last processed). Per-file-path granularity.

### OQ-6: New SSE Event Type

Based on the existing pattern (`NoteInFocusSseEvent` implements `SseEvent` sealed interface with `@Serializable`, `@OmniExport`), a new event type needs:

- A new constant in `SseEventTypes` (e.g., `const val NOTE_CONTENT_UPDATED = "noteContentUpdated"`)
- A new data class (e.g., `NoteContentUpdatedSseEvent`) with fields:
  - `eventId: SseEventId`
  - `timestampEventCreatedMillis: Long`
  - `eventType: String`
  - `filePath: String` -- which file was updated
  - `markdownContent: String` -- the markdown body
  - `frontmatter: SerdeableYamlMap` -- parsed frontmatter (using existing infrastructure)

**Recommendation for frontmatter field type**: `SerdeableYamlMap` via `YamlConversion.toSerdeableYamlMap()`. This leverages existing Micronaut `@Serdeable` serialization.

### OQ-7: File Path Validation

Standard path-traversal prevention: `canonicalPath.startsWith(vault.rootPath)` after canonicalization. Well-understood security practice, cheap to implement, no design question needed.

### OQ-9: Error Handling for Malformed Content

Existing `FrontMatterProcessor` throws `CouldNotParseFrontMatterException` and `MissingFrontmatterException`. These need to be caught and translated to appropriate HTTP error responses in the controller layer. Standard error-handling pattern.

### OQ-10: Concurrency -- Model Thread Safety

The design says "Place the VSCModel to be part of KernelInternalAPI." The cache data structures need thread safety. `ConcurrentHashMap` is the right choice for simple read/write cache operations (consistent with `SseEventBroadcasterImpl` pattern already in the codebase).

---

## Potential Issues

### PI-1: YAML -> JSON -> YAML Round-Trip Lossy-ness (Medium Risk)

The design accepts "ordering of YAML fields can be slightly changed." However, the lossy-ness goes beyond ordering:
- **Multi-line values** (block scalars `|`, `>`) become single-line strings
- **YAML comments** are lost
- **Quoted vs unquoted** distinctions lost (e.g., `"true"` vs `true`)
- **Numeric string quoting** lost (e.g., `version: "1.0"` becomes `version: 1.0`)
- **`YamlConversion.convertLiteralValue()` coercion**: `"true"` -> `Boolean(true)`, `"1.0"` -> `Number(1.0)`

For the **WYSIWYG -> file write** path, this could cause unwanted diffs in version control. However, since the native editor sends the **raw full content** (not parsed-and-reserialized), this issue only affects the WYSIWYG->file path.

**Mitigation**: When writing from WYSIWYG edits, if only markdown body changed, preserve the original frontmatter raw text. Only re-serialize frontmatter if the frontmatter fields actually changed. **OR**: Defer frontmatter editing via WYSIWYG entirely (see OQ-13).

### PI-2: Echo Detection Race with Concurrent Editors (Low Risk)

If both editors are open and the user edits in both rapidly:
1. User edits in WYSIWYG -> server writes to file -> native editor gets filesystem notification -> native editor sends update to server
2. Meanwhile, user also edits in native editor -> sends update to server

The echo detection could incorrectly suppress a genuine native editor edit if it matches cached content. This is unlikely (user editing both editors simultaneously) but the design should acknowledge it.

### PI-3: `Note` Object Lookup by File Path

The design flow requires looking up a `Note` by file path to pass to `NoteMutator`. If the note is not indexed yet (e.g., just created externally), the lookup will fail. The design should specify behavior for this case.

### PI-4: Large File Performance

The design benchmarked 50KB roundtrip at P90 5ms, which is good. PKM notes rarely exceed 50KB. A simple size guard (e.g., reject > 1MB) would be cheap insurance but is low priority.

---

## Questions for Human (Consolidated and Prioritized)

### Priority 1 -- Block Design

1. **#QUESTION_FOR_HUMAN: OQ-1** -- What is the exact shape of the inbound REST request body? Single raw string field `entireContent` or pre-separated `markdownContent` + `frontmatter`?

2. **#QUESTION_FOR_HUMAN: OQ-11** -- How does the webview get content on first open or after SSE reconnection? Is there an existing pull mechanism, or do we need a new REST endpoint (recommended)?

3. **#QUESTION_FOR_HUMAN: OQ-13** -- Is frontmatter editing via WYSIWYG required for V1, or can it be deferred? Deferring would yield significant simplification.

### Priority 2 -- Inform Implementation

4. **#QUESTION_FOR_HUMAN: OQ-5** -- Should we extend `NoteMutator` with a new method for full raw content, or is markdown-only update sufficient for V1? (Answer depends on OQ-13.)

5. **#QUESTION_FOR_HUMAN: OQ-3** -- Should the echo cache store a **set** of recently-sent content strings (within the window) rather than just the last one?

6. **#QUESTION_FOR_HUMAN: OQ-8** -- Is a second SSE event type needed (to ext-host for file refresh), or does `NativeVSCModel` communicate to ext-host through a different mechanism?

### Priority 3 -- Straightforward Recommendations (No Human Input Needed)

7. **OQ-4**: Use server-generated timestamps. No clock skew concern.
8. **OQ-6**: Use `SerdeableYamlMap` for frontmatter in SSE events via existing `YamlConversion.toSerdeableYamlMap()`.
9. **OQ-7**: Standard path-traversal prevention via canonical path check.
10. **OQ-9**: Catch `FrontMatterProcessor` exceptions and translate to HTTP error responses.
11. **OQ-10**: Use `ConcurrentHashMap` for cache thread safety (consistent with `SseEventBroadcasterImpl` pattern).
12. **OQ-12**: No hidden feedback loop from re-index events. Document constraint: VSCModel must not subscribe to kernel file-change events.

---

## Codebase Files Referenced

| File | Relevance |
|------|-----------|
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/NoteMutator.kt` | Interface for note mutation; `updateNoteContentAndWriteToFile` takes markdown-only, needs extension for full content |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/NoteMutatorImpl.kt` | Implementation; shows `MutatorEventStrategyHandler` delegating to `ManualFileChangesEventEmitter` |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/NoteFileWriter.kt` | Low-level file writer interface |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/NoteFileWriterImpl.kt` | Writes full note content via `FrontMatterProcessor.rejoin()` |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/ManualFileChangesEventEmitter.kt` | Emits `IndexChangeRequestEvent` -- first step in the re-index chain from `TRIGGER_POST_MUTATION` |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventListener.kt` | Routes `IndexChangeRequestEvent` to `FileChangeStagingArea` |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/BackgroundFileChangeProcessorCoroutine.kt` | Flushes staging area, calls `FileChangeEventProcessorL1` |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL1.kt` | Splits and delegates to `FileChangeEventProcessorL0`, emits `StagedEntryProcessedEvent` |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL0.kt` | Updates internal indexes (pathToNoteMap, searchIndex, noteNameIndex, noteIdIndex) -- terminal point of the chain |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt` | All event types in the system; confirms `StagedEntryProcessed` is only consumed by awaiters |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/impl/FrontMatterProcessor.kt` | Splits and parses frontmatter; has `splitParseFrontMatter` and `rejoin` methods |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FrontMatter.kt` | Kotlin FrontMatter wraps `InternalYamlMap` |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Note.kt` | Note sealed interface; has `markdownContentRaw()`, `setMarkdownContentRawInMemory()`, `frontMatter`, `noteEntireTextRaw` |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/yaml/YamlConversion.kt` | **Existing** `InternalYamlMap` -> `SerdeableYamlMap` conversion (corrected from previous analysis) |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/yaml/SerdeableYaml.kt` | `@Serdeable` YAML types: `SerdeableYamlMap`, `SerdeableYamlValue` sealed interface |
| `source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefault.kt` | SnakeYAML-based YAML parser (not thread-safe per-instance, safe via factory pattern) |
| `source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/SseEvent.kt` | Sealed interface for SSE events |
| `source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/SseEventTypes.kt` | Event type constants |
| `source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/NoteInFocusSseEvent.kt` | Example SSE event -- pattern to follow |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/SseEventBroadcaster.kt` | Broadcasting SSE events to subscribers; uses `ConcurrentHashMap` pattern |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/KernelInternalAPI.kt` | Where VSCModel will be added |
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/KernelInternalAPIImpl.kt` | Implementation; needs new `vsc` field |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt` | URL path constants; needs new VSC API paths |
| `source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/note/NoteFrontmatter.ts` | TS interface for frontmatter |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseController.kt` | Existing SSE controller pattern |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNote.kt` | Example REST controller pattern |
