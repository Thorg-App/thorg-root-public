# PLAN_REVIEWER Private Notes -- Phase 02 Server

## Validation Summary

### Files Checked
- `MarkdownEditorAutoCompleteController.kt` -- Confirmed: no Operations interface, uses `ThorgKernel` + `OutFactory`, `withRequestContext(out)` pattern
- `MarkdownEditorChangeController.kt` -- Confirmed: same pattern, plus domain-to-DTO mapping via extension functions
- `VSCInternalAPI.kt` -- Confirmed: currently has `activeMarkdownEditor` + `wikiLinkAutoComplete`, adding `wikiLinkResolver` follows pattern
- `VSCInternalAPIImpl.kt` -- Confirmed: simple constructor delegation, easy to extend
- `ThorgKernelBuilder.kt` -- Found exact wiring location at lines 481-487 (wikiLinkAutoCompleteModel creation + VSCInternalAPIImpl construction)
- `ThorgServerConstants.kt` -- Confirmed: VSC.PerView.ActiveMarkdownEditor pattern, plan follows it correctly for WikiLinkResolver
- `NoteNameIndex.kt` -- Confirmed: `notesForName(noteNameLowercase: String): List<Note>` signature matches plan
- `Note.kt` -- Confirmed: `id: NoteId` (typealias String), `title: String`, `vault: Vault`, `fullFilePathStr: String`, `markdownContentRaw(): String` all exist
- `ByExactNameApiRequest.kt` -- Confirmed: uses `@Serializable @Introspected @Serdeable` + `AsgardSerializable`
- Response DTOs -- Confirmed: simpler ones use only `@Serdeable`, some vault-related ones add `@Serializable`
- `MarkdownEditorAutoCompleteControllerIntegTest.kt` -- Confirmed pattern: extends `MicronautAsgardDescribeSpec`, uses `isIntegTestEnabled()`, tests bean presence + URL constants + HTTP call

### Key Finding: No `request/vsc/` Directory Exists Yet
Glob for `serverInterface/data/request/vsc/*.kt` returned no results. The plan creates new files in `request/vsc/` and `response/vsc/` subdirectories. The `response/vsc/` directory already exists (has `MarkdownEditorChangeApiResponseMapper.kt`). The `request/vsc/` directory is NEW and will need to be created. This is fine but worth noting for the implementor.

### Operations Interface Validation
Grep for "Operations" in `controller/vsc/` returned no files. The task spec mentions `WikiLinkResolverOperations` but this pattern is NOT used by any VSC controller. The plan's decision to skip it is correct.

### `@Introspected` Usage Pattern
- ALL request DTOs have `@Introspected`
- ZERO response DTOs have `@Introspected`
- This makes sense: Micronaut needs `@Introspected` for request body deserialization with bean introspection, but responses are serialized without needing it

### NoteId Type
`NoteId` is `typealias NoteId = String`, so the plan's `id: String` in domain result types and the `selectedNoteId: String?` parameter both align correctly.

## Items I Decided Not to Flag

1. The plan puts extension functions (mapping) in the response DTO files. An alternative would be a separate mapper file (like `MarkdownEditorChangeApiResponseMapper.kt`). But since the mapper in the existing pattern lives in `response/vsc/` anyway, putting the mapping function in the same file as the response DTO is actually simpler (fewer files). This is fine.

2. The plan uses `suspend fun` on the model methods even though the current implementation just calls `noteNameIndex.notesForName()` which is already `suspend`. This is correct -- the model should be suspend-ready since it calls a suspend function on `NoteNameIndex`.

3. The test plan mentions MockK as a possibility. Since `NoteNameIndex` is an interface, a simple fake implementation backed by a map is cleaner and preferred per project conventions (composition over mocking frameworks). The plan already suggests this as an alternative. Good.
