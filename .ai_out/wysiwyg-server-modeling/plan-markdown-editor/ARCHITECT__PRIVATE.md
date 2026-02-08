# ARCHITECT Private State -- WYSIWYG Server Modeling

## Session Date
2026-01-27

## Iteration Round
Round 2 -- Addressed ARCHITECTURE_REVIEWER feedback.

## What I Did (Round 1)
- Read the full design document at `/home/nickolaykondratyev/dendron_ws/thorg-vault-private/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`
- Explored codebase for all relevant components mentioned in the task context
- Analyzed the design with focus on markdown content serialization gaps
- Produced 10 open questions and 4 potential issues

## What I Did (Round 2)
- Accepted all 4 reviewer feedback items (MC-1, MC-5, MC-2, S-1)
- **MC-1 (Webview Initial Load)**: Added as OQ-11. Recognized this as a fundamental gap -- the design only covers push (SSE), not pull (initial load / reconnection).
- **MC-5 (YamlConversion)**: Read `YamlConversion.kt` and `SerdeableYaml.kt`. Confirmed the existing `InternalYamlMap` -> `SerdeableYamlMap` conversion path. Corrected my inaccurate statement in OQ-2.2.
- **MC-2 (Re-index Cascading)**: Traced the full event chain through 8 steps:
  - `NoteMutatorImpl` -> `MutatorEventStrategyHandler` -> `ManualFileChangesEventEmitter.emitFilesModified()`
  - -> `IndexChangeRequestEvent` -> `IndexChangeRequestEventListener` -> `FileChangeStagingArea`
  - -> `BackgroundFileChangeProcessorCoroutine` -> `FileChangeEventProcessorL1` -> `FileChangeEventProcessorL0`
  - -> Updates indexes (pathToNoteMap, searchIndex, noteNameIndex, noteIdIndex)
  - -> Emits `StagedEntryProcessedEvent` (only consumed by `SingleFileProcessedAwaiter`)
  - **Conclusion**: No hidden feedback loop exists today. Added design constraint for VSCModel.
- **S-1 (PARETO)**: Added as OQ-13 with clear PARETO analysis. Deferring frontmatter editing delivers 80% value at ~50% cost.
- Reorganized all OQs into 3 priority tiers per reviewer suggestion.

## Key Codebase Findings

### FrontMatter Infrastructure (Kotlin)
- `FrontMatter` at `thorgCore/src/jvmMain/.../data/core/FrontMatter.kt` wraps `InternalYamlMap`
- `FrontMatterProcessor` at `thorgCore/src/jvmMain/.../markdown/shallowParse/impl/FrontMatterProcessor.kt` handles split/rejoin
- `YamlMapperDefault` uses SnakeYAML (not thread-safe per instance, uses factory)
- `NoteFileWriterImpl` calls `FrontMatterProcessor.rejoin(frontMatterMap, rawContent)` for writing

### YamlConversion Infrastructure (CORRECTED)
- `YamlConversion.toSerdeableYamlMap()` at `thorgServer/.../data/yaml/YamlConversion.kt` -- ALREADY EXISTS
- Converts `InternalYamlMap` to `SerdeableYamlMap` (Micronaut `@Serdeable`)
- `convertLiteralValue()` does type coercion: "true" -> Boolean, numeric strings -> Number(double)
- Has `TODO: Add unit tests` -- recently created, may need validation

### Note Interface
- `Note.markdownContentRaw()` - markdown only
- `Note.setMarkdownContentRawInMemory(content)` - markdown only, NO frontmatter setter
- `Note.noteEntireTextRaw` - full text from memory
- `Note.frontMatter` - read-only FrontMatter

### NoteMutator
- `updateNoteContentAndWriteToFile(note, newMarkdownContent)` - markdown-only update
- Does NOT have a method for updating full content (frontmatter + markdown)
- This is a significant gap for the design

### Event Chain (TRIGGER_POST_MUTATION) -- NEW in Round 2
- `ManualFileChangesEventEmitter` -> `IndexChangeRequestEvent` -> `IndexChangeRequestEventListener`
- -> `FileChangeStagingArea` -> `BackgroundFileChangeProcessorCoroutine` -> `FileChangeEventProcessorL1`
- -> `FileChangeEventProcessorL0` (updates indexes) -> `StagedEntryProcessedEvent`
- `StagedEntryProcessedEvent` only consumed by `SingleFileProcessedAwaiter` -- NO server/SSE layer consumption
- **No hidden feedback loop**

### SSE Infrastructure
- `SseEvent` sealed interface in thorgCoreShared (commonMain)
- `SseEventTypes` constants object
- `SseEventBroadcaster` singleton with `subscribe(streamId)` and `broadcast(streamId, event)`
- `SseStreamId` enum: `ThorgMainWebview`, `ThorgExtHost`
- No existing `/vsc/api/` endpoints -- all new

## Top 5 Risks (Prioritized -- Updated)
1. **Webview initial load / reconnection not addressed** (NEW -- from MC-1)
2. **NoteMutator lacks full-content update method** -- cannot update frontmatter through existing API
3. **Wire format undefined** -- request/response DTOs not specified
4. **Echo detection semantics undefined** -- single-value vs set cache, what exactly is compared
5. **YAML round-trip lossy-ness** -- could cause spurious VCS diffs (mitigated if frontmatter editing deferred per OQ-13)

## Open Questions Raised
See ARCHITECT__PUBLIC.md for full list. 6 questions tagged #QUESTION_FOR_HUMAN, organized into 3 priority tiers.

## Next Invocation Context
If re-invoked, the human will likely have answered some of the #QUESTION_FOR_HUMAN items (especially OQ-1, OQ-11, OQ-13).
Focus areas would then shift to:
- Validating specific DTO designs based on wire format answer
- Component decomposition for VSCModel / NativeVSCModel / ThorgMainWebviewModel
- Defining the echo cache data structure based on set vs last-one answer
- If frontmatter editing deferred: simplifying the design significantly
- If frontmatter editing in V1: addressing the NoteMutator extension and round-trip lossiness
