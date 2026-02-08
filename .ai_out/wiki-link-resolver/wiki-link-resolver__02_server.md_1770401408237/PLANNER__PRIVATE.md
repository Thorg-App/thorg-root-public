# PLANNER Private Notes -- Phase 02 Server

## DTO Placement Decision Deep Dive

The core tension: task spec says "JVM-only DTOs in thorgServer", but model interface lives in `thorgCore` which cannot depend on `thorgServer`.

Three options analyzed:
- **A** (shared KMP DTOs in `thorgCoreShared`): Rejected by task spec. JSON List serialization becomes KtList.
- **B** (domain types in model, controller maps): CHOSEN. Clean separation. Model stays pure. Controller is adapter.
- **C** (DTOs in `thorgCore` jvmMain): Wrong -- adds Micronaut deps to thorgCore.

The existing `WikiLinkAutoCompleteModel` uses shared DTOs directly because those DTOs were put in `thorgCoreShared` with `@Serializable` + `@OmniExport`. For this feature, we explicitly avoid that pattern.

## Key Patterns Observed

### VSC Controller Pattern
- VSC controllers do NOT use separate Operations interfaces (unlike `thorg` controllers like `ControllerGetNotes` which implement `GetNotesOperations`).
- VSC controllers have `@Post` directly on methods.
- Both `MarkdownEditorAutoCompleteController` and `MarkdownEditorChangeController` confirm this pattern.

### DTO Pattern in serverInterface
- DTOs use triple annotation: `@Serializable @Introspected @Serdeable` (see `ByExactNameApiRequest`)
- Some simpler response DTOs only use `@Serializable @Serdeable` (see `VaultApiReply`)
- DTOs in `serverInterface` do NOT need `@SerdeImport` in `SerdeConfiguration.kt` -- that is only for deep-library classes.
- The `@Introspected` annotation is used on request DTOs for Micronaut's annotation-based validation/binding. Consistently use it on request DTOs.

### Mapping Pattern
- `MarkdownEditorChangeController` maps domain results to API DTOs via extension functions in the response package: `result.toNativeEditorApiResponse()`
- This is the exact pattern we follow: extension functions on the domain result types, defined in the same file as the API response DTOs.

### ThorgKernelBuilder Wiring
- Models are instantiated near the end of `build()` method, around lines 473-487.
- `WikiLinkResolverModelImpl` only needs `noteNameIndex` which is already instantiated at line 301-305.
- Pattern: create model instance, pass to `VSCInternalAPIImpl` constructor.

## Test Infrastructure Concerns

### For Model Unit Tests
- `NoteNameIndex` is an interface with `suspend fun notesForName(noteNameLowercase: String): List<Note>`
- `Note` is a `sealed interface` -- cannot be directly instantiated or mocked trivially.
- Need to check what test infrastructure exists:
  - `thorgCoreTestTools` has `TestNoteFactory` (accessible in `ThorgKernelDescribeSpec`)
  - MockK might be available in test deps
  - There may be existing test Note implementations
- The implementor should search for: `class.*Note` in test sources, or check if `mockk` is in dependencies.
- Worst case: create a simple stub `NoteNameIndex` that wraps a `Map<String, List<Note>>`, and use MockK for Note objects.

### For Controller Integ Tests
- `MicronautAsgardDescribeSpec` provides `httpClient`, `applicationContext`, `micronautTestWorkspace`
- `micronautTestWorkspace.copied.searchTestNotes` provides test notes with known names
- The integ test needs `isIntegTestEnabled()` guard as all integ tests do

## NoteNameIndex.notesForName
- Takes `noteNameLowercase: String` -- the parameter name makes clear it expects lowercase input.
- The model should call `target.lowercase()` before passing to `notesForName`.

## Note Fields Mapping
- `note.title` -> title
- `note.id` -> id (NoteId is typealias for String)
- `note.vault.name` -> vaultName
- `note.fullFilePathStr` -> path
- `note.markdownContentRaw()` -> rawMarkdownWithoutFrontmatter (for transclusion)

## alias Parameter
Per task spec: "alias is passed through in the request but does NOT affect note lookup". The controller receives it in the request DTO but does NOT pass it to the model. This is intentional -- the TS client sends alias for potential future use, but the server ignores it for now.
