# Research Notes (Private)

## Key Code Snippets for Implementation

### VaultInternalAPIImpl Current Constructor (line 33-43)
```kotlin
class VaultInternalAPIImpl(
  private val vaultManager: VaultManager,
  private val validator: VaultRegistrationValidator,
  private val noteIdGenerator: NoteIdGenerator,
  private val nowProvider: NowProvider,
  private val yamlMapper: YamlMapper,
  private val recentVaultsProvider: RecentVaultsProvider,
  private val directoryWorkspace: DirectoryWorkspace,
  outFactory: OutFactory,
) : VaultInternalAPI {
```

### ThorgKernelBuilder VaultInternalAPIImpl instantiation (line 441-451)
```kotlin
val vaultInternalApi = VaultInternalAPIImpl(
  vaultManager = vaultManager,
  validator = vaultRegistrationValidator,
  noteIdGenerator = NoteIDGeneratorImpl(),
  nowProvider = nowProvider,
  yamlMapper = yamlMapper,
  recentVaultsProvider = recentVaultsProvider,
  directoryWorkspace = directoryWorkspace,
  outFactory = outFactory,
)
```

### EventEmitter interface (EventSystem.kt line 8-27)
```kotlin
interface EventEmitter {
  suspend fun enqueueEventForEmission(
    event: Event,
    ignoreIfClosing: Boolean = false,
  )
  suspend fun enqueueEventForEmission(events: List<Event>)
}
```

### PathToNoteMap.getNotes() - for getting all notes
```kotlin
suspend fun getNotes(): List<Note>
```

### Note.vault property - for filtering by vault
```kotlin
val vault: Vault  // on Note interface, line 141
```

### Vault.directory - for comparing vaults
```kotlin
val directory: Directory  // on Vault interface, line 15
```

## Implementation Details to Remember

1. `eventSystem: EventSystem` implements `EventEmitter`, so we can use `EventSystem` as the type

2. For de-indexing, compare vault directories (not vault objects directly):
   ```kotlin
   note.vault.directory.absoluteNormalizedPathStr == directory.absoluteNormalizedPathStr
   ```

3. `vault.noteCandidateFiles()` returns `List<File>`, need to map to `FilePath`:
   ```kotlin
   file.path  // File.path is FilePath
   ```

4. PathToNoteMap is available at:
   - `workspace.supporters.pathToNoteMap`
   - Or pass directly from `WorkspaceSupporters` in ThorgKernelBuilder

5. At ThorgKernelBuilder line 441, we have access to:
   - `eventSystem` (line 127)
   - `pathToNoteMap` is created at line 305 as part of `NoteSearch` bundle
   - Actually: `pathToNoteMap` is inside `instantionUnparsedResult.noteSearch.pathToNoteMap`

## Alternative: Pass Workspace Instead

Could pass `Workspace` to VaultInternalAPIImpl instead of `PathToNoteMap`:
- Pros: Access to all workspace functionality
- Cons: Larger dependency, circular dependency risk

Decision: Pass `PathToNoteMap` directly - more focused dependency

## Test Files to Reference

- `IndexChangeRequestEventIntegTest.kt` - shows how to emit events and verify indexing
- `ThorgKernelDescribeSpec` - base class for integration tests with kernel

## Questions Resolved During Research

Q: Does `vault.noteCandidateFiles()` work for newly created vaults?
A: Yes, it scans the directory for markdown files. Works as long as directory exists.

Q: What if workspace.notes() is called during initialization?
A: VaultInternalAPIImpl is used for runtime operations (user-triggered), not during init.
   During init, vaults are loaded from config and files are parsed directly.

Q: Is there a risk of IndexChangeRequestEventListener not being registered?
A: No for runtime operations. The listener is registered in `setupIndexUpdateListener()`
   which runs during Initializer.initializeImpl() BEFORE user can interact with the system.

## Sequence for Implementation

1. Modify VaultInternalAPIImpl constructor to add EventEmitter and PathToNoteMap
2. Update register() to emit TO_INDEX events after vault added
3. Update deregister() to emit TO_DEINDEX events after vault removed
4. Update ThorgKernelBuilder to pass new dependencies
5. Write integration tests

## File Paths (Absolute)

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventIntegTest.kt`
