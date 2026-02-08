# PLANNER Private Context - Phase 02: API and Controller

## Key Files Analyzed

### Phase 01 Implementation (already exists)
- `AutoCompletionSearcher.kt` - Interface at `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcher.kt`
- `AutoCompletionSearcherImpl.kt` - Implementation with 14 parallel queries, 5-second timeout
- `AutoCompletionResult.kt` - Contains `AutoCompletionItem` with noteName, noteId, noteTitle, vaultName, vaultPath

### Patterns Identified

1. **API Types Pattern** (from `MarkdownNativeEditorChangeApiRequest.kt`):
   - Use `@OmniExport` and `@Serializable` annotations
   - Location: `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/`

2. **Controller Pattern** (from `MarkdownEditorChangeController.kt`):
   - Use `@Controller` with path from `ThorgServerConstants`
   - Use `@Post` with suffix
   - Inject `ThorgKernel` and `OutFactory`
   - Use `withRequestContext` wrapper
   - Access model via `thorgKernel.api.vsc.activeMarkdownEditor`

3. **URL Constants Pattern** (from `ThorgServerConstants.kt`):
   - Nested objects for path hierarchy
   - `Suffix` object for endpoint-specific paths
   - Already has `VSC.PerView.ActiveMarkdownEditor` - just add `AUTO_COMPLETE` suffix

4. **Kernel Wiring Pattern** (from `ThorgKernelBuilder.kt`):
   - Create instances directly in `build()` method
   - Pass dependencies via constructor
   - `SearchRequestConverterImpl` created inside `SearchRequestProcessorImpl` - we need to create our own instance

5. **Serde Registration Pattern** (from `SerdeConfiguration.kt`):
   - Use `@SerdeImport(ClassName::class)` for each class
   - Register request, response, and any nested types

6. **Integration Test Pattern** (from `MarkdownEditorChangeControllerIntegTest.kt`):
   - Extend `MicronautAsgardDescribeSpec`
   - Use `isIntegTestEnabled()` guard
   - Access `httpClient`, `applicationContext`, `thorgKernel`, `micronautTestWorkspace`

## Design Decisions

1. **Single vs Separate Controller**: Using the same `ActiveMarkdownEditor` path but adding a new endpoint suffix. Could create separate controller class for clarity.

2. **API Type Naming**: Using `WikiLinkAutoCompleteApiRequest/Response` rather than generic names to be explicit about purpose.

3. **AutoCompletionSearcher Creation**: Creating `SearchRequestConverterImpl` directly (not reusing from `SearchRequestProcessorImpl.searchRequestConverter` which is a val property, not injectable).

## Implementation Order Rationale

1. API types first - needed by all other components
2. Interface before implementation
3. Implementation before kernel wiring (compilation dependency)
4. URL constants before controller (path reference)
5. Controller before tests
6. Serde config can be done anytime after API types
7. Integration tests last (require all components)

## Potential Issues

1. **SearchRequestConverter**: Need to ensure we create an instance properly - it's currently created inside `SearchRequestProcessorImpl`, not exposed. Solution: Create our own instance in `ThorgKernelBuilder`.

2. **Constructor Change to ThorgMarkdownEditorModelImpl**: Adding a new required constructor parameter will require updating all instantiation sites (only one: `ThorgKernelBuilder`).

## Testing Notes

- Integration tests use `MicronautAsgardDescribeSpec` which provides:
  - `httpClient` for HTTP requests
  - `micronautTestWorkspace.copied.searchTestNotes` for test data
  - `applicationContext` for bean verification
  - `thorgKernel` for kernel access
