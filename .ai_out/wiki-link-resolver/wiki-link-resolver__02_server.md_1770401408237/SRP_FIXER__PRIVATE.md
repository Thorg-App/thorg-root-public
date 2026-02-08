# SRP_FIXER: Private Notes

## Analysis Process

### Full file list analyzed
1. `WikiLinkResolverModel.kt` -- interface + domain types
2. `WikiLinkResolverModelImpl.kt` -- model implementation
3. `WikiLinkResolverApiRequest.kt` -- request DTO
4. `WikiLinkResolverMetadataApiResponse.kt` -- metadata response DTO + mapper
5. `WikiLinkResolverTransclusionApiResponse.kt` -- transclusion response DTO + mapper
6. `WikiLinkResolverController.kt` -- HTTP controller
7. `FakeNoteNameIndex.kt` -- test fake
8. `WikiLinkResolverModelImplTest.kt` -- model unit tests
9. `WikiLinkResolverControllerIntegTest.kt` -- controller integration tests

### Context gathered for comparison
- `MarkdownEditorAutoCompleteController.kt` -- existing controller pattern
- `MarkdownEditorChangeController.kt` -- existing controller pattern with mappers
- `MarkdownEditorChangeApiResponseMapper.kt` -- existing mapper pattern
- `WikiLinkAutoCompleteModel.kt` -- existing model interface pattern
- `WikiLinkAutoCompleteModelImpl.kt` -- existing model impl pattern
- `VSCInternalAPI.kt` -- container interface

### Considered but rejected

**API DTO composition**: I considered making `WikiLinkResolvedTransclusionApiItem` compose `WikiLinkResolvedNoteApiItem`, but this would change the JSON wire format (from flat to nested). The API DTOs are a serialization boundary concern and flat is better for the consumer. The duplication at the API layer is acceptable because:
1. API DTOs have their own independent axis of change (wire format compatibility)
2. The fields are purely structural (no behavioral logic)
3. Keeping the JSON flat is a deliberate API design choice

**Full data class field duplication vs composition trade-off**: The composition approach adds one level of indirection (`transclusion.note.title` vs `transclusion.title`). This is a minor readability cost that is far outweighed by the SRP benefit of having a single definition of "resolved note metadata". The Change Together Test clearly shows these 4 fields will always change together.

### What went well
- The code already had good separation at the architecture level (controller / model / DTOs)
- The `resolveNotes()` extraction in the model impl was already DRY for the lookup logic
- Only the data mapping had the scattered responsibility issue

### Pre-existing build issue
- `asgardGit:jvmTest` fails due to SSH key integ test in sandbox environment (documented, unrelated)
