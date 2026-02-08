# PLANNER Private Context

## Codebase Understanding

### Key Patterns Discovered

1. **Internal API Pattern:**
   - Interface in `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/`
   - Implementation in `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/`
   - Exposed via `KernelInternalAPI.property`

2. **SSE Event Pattern:**
   - Event types defined in `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/`
   - Translators in `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/`
   - Broadcaster handles multicasting via Reactor Sinks

3. **Controller Pattern:**
   - Constants in `ThorgServerConstants`
   - Request/Response DTOs in `serverInterface/data/`
   - Controllers use `withRequestContext(out) { ... }`

### Files Analyzed

- `KernelInternalAPI.kt` - Interface for internal APIs
- `KernelInternalAPIImpl.kt` - Simple delegation pattern
- `NoteMutator.kt` and `NoteMutatorImpl.kt` - File write operations
- `ThorgExtHostSseController.kt` - SSE controller pattern
- `SseEventBroadcaster.kt` - Multicast via Reactor Sinks
- `SseEventTranslator.kt` - OCP pattern for adding new event types
- `FocusedNoteChangedSseTranslator.kt` - Routing by origin
- `YamlConversion.kt` - Frontmatter serialization

### Architecture Review Context

Read from:
- `/.ai_out/WYSIWYG-editor-server-modeling/master/ARCHITECTURE_REVIEWER__PUBLIC.md`
- `/.ai_out/wysiwyg-server-modeling/plan-markdown-editor/ARCHITECTURE_REVIEWER__PUBLIC.md`

Key points:
- Design is APPROVED
- Whole-document sync is the right approach
- Echo detection with 5-second window is sound
- Minor concern: Asymmetric echo handling (document the client contract)

### Dependencies

Caffeine not currently in the project. Needs to be added:
- Version: 3.1.8
- Location: `gradle/libs.versions.toml`

## Implementation Notes for Self

### Echo Cache Design
The echo cache should use a composite key of `(filePath, contentHash)`. Content hash can be MD5 for speed - we don't need cryptographic security, just collision resistance for echo detection.

### Path Validation
Must check:
1. Path is absolute
2. Path is canonical (resolves symlinks)
3. Path starts with a registered vault path

### NoteMutator Usage
Use `updateNoteContentAndWriteToFile` for existing notes. This method:
1. Updates markdown content
2. Writes to file
3. Triggers file change events for re-indexing

However, the architecture review mentions frontmatter updates. Need to check if there's a method that updates both markdown AND frontmatter. If not, may need to extend NoteMutator.

**Resolution:** The architecture review OQ-5 mentions this. For V1, focus on markdown-only. Frontmatter updates can be Phase 2.

### Typo in Directory Name
Note: There's a typo in the codebase: `itnernalApi` should be `internalApi`. The plan follows the existing typo for consistency.

## Open Items for Implementation

1. **Content Hash Algorithm:** MD5 recommended (fast, sufficient for echo detection)
2. **Frontmatter JSON Format:** Use `YamlConversion.toSerdeableYamlMap()`
3. **Event Emission:** ThorgMarkdownEditorModelImpl should emit `MarkdownContentChangedEvent` after successful write

## Review Feedback Addressed (Round 1)

### Accepted Items
1. **CRITICAL-1:** Restructured VSCInternalAPI to contain ThorgMarkdownEditorModel (matches architecture)
2. **CRITICAL-2:** Renamed `recordAndCheckIfEcho` to `recordAndShouldProcess` (clearer semantics)
3. **MAJOR-1:** Staleness check deferred to V2 with explicit PARETO rationale
4. **MAJOR-2:** Consolidated to single controller with two endpoints (DRY)
5. **MAJOR-3:** Added explicit event emission mechanism documentation
6. **MINOR-2:** Added origin field to MarkdownContentChangedEvent
7. **MINOR-3:** Documented MD5 as hash algorithm
8. **MINOR-4:** Documented @Serializable annotations needed
9. **Duration wrapper:** Now uses kotlin.time.Duration
10. **Defensive logging:** Added as acceptance criterion

### Rejected Items
1. **MINOR-1:** Typo fix (`itnernalApi` -> `internalApi`) rejected as separate refactoring task

## Plan Status

**ITERATION:** 1 (post-review)
**STATUS:** Ready for implementation handoff

All CRITICAL and MAJOR concerns addressed. Plan updated at:
- `.ai_out/wysiwyg-sync/sync-state-impl/detailed_plan.md`

Public communication updated at:
- `.ai_out/wysiwyg-sync/sync-state-impl/PLANNER__PUBLIC.md`
