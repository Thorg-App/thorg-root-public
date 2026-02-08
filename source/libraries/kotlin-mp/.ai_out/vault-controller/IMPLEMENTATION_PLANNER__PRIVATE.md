# IMPLEMENTATION_PLANNER Private Notes

## Research Summary

### Existing Patterns Discovered

#### 1. KernelInternalAPI Pattern
- `KernelInternalAPI` is an interface in `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/KernelInternalAPI.kt`
- Currently has single property: `note: NoteInternalAPI`
- `NoteInternalAPI` has sub-API: `creation: NoteCreationAPI`
- Implementation: `KernelInternalAPIImpl` takes `NoteInternalAPI` in constructor
- Wired up in `ThorgKernelBuilder.kt` at line ~438

#### 2. VaultManager Pattern
- Located at `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultManagerImpl.kt`
- Already has:
  - `addVault(directory: Directory): Vault` - creates vault, registers, persists
  - `removeVault(directory: Directory): Vault?` - removes from registry, persists
- Uses: `VaultFactory`, `VaultRegistry`, `VaultConfigStore`
- Does NOT handle root.md validation/creation (this is new requirement)

#### 3. Controller Pattern
- Example: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNote.kt`
- Uses `@Controller(ThorgServerConstants.UrlPath.XXX.PATH)`
- Injects `ThorgKernel` and `OutFactory`
- Calls `thorgKernel.api.note.creation.xxx(request.toInternal())`
- Operations interface defines HTTP annotations

#### 4. Note ID Generation
- `NoteIdGenerator` interface in `thorgCore/src/commonMain/kotlin/com/thorg/core/util/NoteIdGenerator.kt`
- `NoteIDGeneratorImpl` generates 25-char alphanumeric lowercase IDs
- Used by `NewNoteFactoryImpl` for creating notes

#### 5. FrontMatter ID Extraction
- In `NoteShallowParserL1Impl.extractId()` - throws `MissingFrontMatterRequiredValueException` if id missing
- FrontMatter uses `InternalYamlMap` internally
- ID is retrieved via `frontMatter.get("id")` as `InternalYamlLiteral`

#### 6. Exception Pattern
- `VaultAlreadyExistsException` extends `NonRetryableException`
- `MissingFrontMatterRequiredValueException` extends `NonRetryableException` with `shouldOmitStackTraceFromLogging = true`

### Key Design Decisions Made

1. **Where to put root.md validation logic?**
   - Decision: Create new `VaultRegistrationValidator` service
   - Rationale: SRP - validation is separate concern from VaultManager's CRUD operations
   - VaultInternalAPI will orchestrate: validate -> VaultManager.addVault()

2. **Exception for malformed root.md (missing id)?**
   - Decision: Create `VaultRootMdMalformedException`
   - Extends `NonRetryableException` with `shouldOmitStackTraceFromLogging = true` (expected scenario)

3. **API Structure (REVISED after review):**
   - `VaultInternalAPI` defined in `KernelInternalAPI.kt` (same file as NoteInternalAPI)
   - Methods take `Directory` directly (no wrapper request classes)
   - `register(directory: Directory): VaultRegistrationResult`
   - `deregister(directory: Directory): Vault?`
   - Only `VaultRegistrationResult` data class needed (vault + rootMdCreated flag)

4. **ThorgServerConstants path:**
   - `/vault` base path
   - `/vault/register` - POST
   - `/vault/deregister` - POST

5. **RootMdCreator (REVISED after review):**
   - Keep as private function in `VaultInternalAPIImpl` instead of separate class
   - Simple operation (~10-15 lines) with no clear reuse case yet
   - YAGNI principle applies

### Review Feedback Response

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Simplify request data classes | ACCEPT | KISS: `Directory` param is sufficient, no need for wrapper classes |
| Clarify VaultInternalAPI location | ACCEPT | Pattern match: `NoteInternalAPI` is in `KernelInternalAPI.kt` |
| Inline RootMdCreator | ACCEPT | YAGNI: single use site, ~10-15 lines, extract later if needed |

### Files to Reference

| Purpose | File |
|---------|------|
| KernelInternalAPI definition | `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/KernelInternalAPI.kt` |
| KernelInternalAPI impl | `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/KernelInternalAPIImpl.kt` |
| NoteInternalAPI impl | `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/NoteInternalAPIImpl.kt` |
| NoteCreationAPI impl | `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/NoteCreationAPIImpl.kt` |
| Kernel wiring | `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` |
| VaultManager interface | `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultManager.kt` |
| VaultManager impl | `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultManagerImpl.kt` |
| Controller example | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNote.kt` |
| Operations example | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/NewNoteOperations.kt` |
| NoteIdGenerator | `thorgCore/src/commonMain/kotlin/com/thorg/core/util/NoteIdGenerator.kt` |
| FrontMatter parsing | `thorgCore/src/commonMain/kotlin/com/thorg/core/markdown/shallowParse/NoteShallowParserL1.kt` |
| Exception example | `thorgCore/src/commonMain/kotlin/com/thorg/core/exception/MissingFrontMatterRequiredValueException.kt` |
| Server constants | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt` |
| API request example | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/newNote/CreateNoteApiRequest.kt` |
| Test example | `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/noteLifeCycle/createNewNote/CreateNewNote_ActualCreation_IntegTest.kt` |

### File Count Summary (after revisions)

| Category | Original | After Review |
|----------|----------|--------------|
| thorgCore data classes | 5 | 1 |
| thorgCore logic | 3 | 2 |
| thorgCore exception | 1 | 1 |
| thorgServer DTOs | 4 | 4 |
| thorgServer controller | 2 | 2 |
| Tests | 3 | 2 |
| **Total new files** | **18** | **12** |
| Files to modify | 4 | 4 |
