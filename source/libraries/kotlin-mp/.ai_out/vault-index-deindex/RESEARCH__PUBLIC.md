# Research: Vault Index/De-Index Feature

## Summary

- **VaultInternalAPIImpl is the correct location** for triggering indexing/de-indexing operations, as it orchestrates higher-level vault lifecycle operations and can be extended with EventEmitter dependency
- **IndexChangeRequestEvent** is the established mechanism for explicit index operations, already used in tests and handled by `IndexChangeRequestEventListener`
- **For indexing**: Use `vault.noteCandidateFiles()` to get file list, then emit `IndexChangeRequestEvent` with `IndexIntent.TO_INDEX` for each file
- **For de-indexing**: Use `workspace.notes().filter { it.vault == removedVault }` to get notes, then emit `IndexChangeRequestEvent` with `IndexIntent.TO_DEINDEX` for each file path
- **Initialization order is safe**: VaultInternalAPIImpl is created before Initializer runs, and EventSystem is available from the start

## Research Questions Addressed

1. **Is VaultInternalAPIImpl the right place for indexing/de-indexing logic?**
2. **How is IndexChangeRequestEvent currently used?**
3. **What's the initialization order?**
4. **Are there race conditions to consider?**
5. **What happens if indexing fails partway through?**

---

## Findings

### 1. VaultInternalAPIImpl vs VaultManagerImpl

**VaultManagerImpl** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/vault/impl/VaultManagerImpl.kt`):
- Low-level coordinator between `VaultRegistry` (in-memory) and `VaultConfigStore` (persistence)
- Handles `addVault()` and `removeVault()` operations
- Does NOT have access to EventEmitter or Workspace
- Single Responsibility: vault registry management + persistence

**VaultInternalAPIImpl** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`):
- High-level API wrapping VaultManager
- Handles validation, root.md creation, and delegates to VaultManager
- Already has access to `vaultManager`, `directoryWorkspace`, `outFactory`
- Current dependencies do NOT include EventEmitter

**Recommendation**: VaultInternalAPIImpl is the right place. It already handles the "before" work (validation, root.md creation) and "after" work should be indexing. Adding EventEmitter dependency follows the existing pattern (see `ManualFileChangesEventEmitter`).

### 2. IndexChangeRequestEvent Usage

**Definition** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/IndexChangeRequestEvent.kt`):
```kotlin
data class IndexChangeRequestEvent(
  val filePath: FilePath,
  val intent: IndexIntent,  // TO_INDEX or TO_DEINDEX
  val extraDebugInfo: String? = null,
) : Event(EventType.IndexChangeRequest)
```

**Event Flow**:
1. Event emitted via `eventEmitter.enqueueEventForEmission(event)`
2. `IndexChangeRequestEventListener` receives it and adds to `FileChangeStagingArea`
3. `FileChangeEventProcessorL0` processes staged entries
4. Indexing/de-indexing happens through the standard pipeline

**Existing Usage Patterns** (from `EnsureNoteIndexedLogic.kt`, `ManualFileChangesEventEmitter.kt`):
```kotlin
// Emit single event
eventSystem.enqueueEventForEmission(
  IndexChangeRequestEvent(
    filePath = file.path,
    intent = IndexIntent.TO_INDEX,
    extraDebugInfo = "vault_registered",
  ),
)

// Emit batch (from ManualFileChangesEventEmitter)
eventEmitter.enqueueEventForEmission(
  filePaths.map { filePath ->
    FileNotificationEvent(filePath, updateType)
  },
)
```

### 3. Initialization Order

From `ThorgKernelBuilder.kt` (lines 440-460):
```
VaultRegistrationValidator created
  -> VaultInternalAPIImpl created (line 441)
     -> KernelInternalAPIImpl wraps it
        -> InternalObjects created
           -> ThorgKernelImpl created
              -> Initializer created
```

From `Initializer.kt`:
- `eventSystem` is passed to Initializer and is available from kernel start
- `IndexChangeRequestEventListener` is registered in `setupIndexUpdateListener()` (line 411-417)

**Key Insight**: `VaultInternalAPIImpl` is created BEFORE the kernel is fully initialized. For runtime vault add/remove operations, the EventSystem will already be initialized and listeners registered.

### 4. Race Conditions and Edge Cases

**Potential Issues Identified**:

1. **Vault add during initialization**: If a vault is added before `IndexChangeRequestEventListener` is registered, events would be lost
   - **Mitigation**: Vault add/remove is a user action that happens AFTER full initialization

2. **De-indexing notes that don't exist in workspace.notes()**: If a note was never indexed, de-index request is a no-op
   - **Existing behavior**: `IndexChangeRequestEventIntegTest` test "SHOULD handle de-index request for non-indexed file gracefully" confirms this is safe

3. **Concurrent vault operations**: Multiple vault adds/removes at the same time
   - **Existing protection**: `VaultRegistry` uses synchronization (mutex/thread-safe collections)

4. **Event deduplication**: Multiple events for the same file path
   - **Existing protection**: `FileChangeStagingArea` handles deduplication by file path

### 5. Partial Failure Handling

**Current behavior (no rollback)**:
- If indexing fails partway through, some files will be indexed, others not
- Vault is already registered in VaultManager before indexing starts
- This is acceptable because:
  1. File watcher will eventually catch up
  2. User can trigger re-sync manually
  3. IndexChangeRequestEvent supports re-indexing

**Recommendation**: Log failures but don't rollback vault registration. This follows the "eventually consistent" pattern already used for file watching.

---

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **A: VaultInternalAPIImpl + EventEmitter** | Add EventEmitter dependency to VaultInternalAPIImpl, emit IndexChangeRequestEvent in register/deregister | Follows existing patterns; Single responsibility for each class; Uses established event flow | Requires modifying constructor; Needs Workspace access for de-indexing | Low | Production implementation |
| **B: VaultManagerImpl + EventEmitter** | Add EventEmitter directly to VaultManager | Lower in stack, captures all vault changes | Violates SRP (VaultManager = registry + persistence, not indexing); Would need Workspace access | Medium | Not recommended |
| **C: Separate VaultIndexingService** | Create new service that listens to vault change events | Clean separation; Decoupled | Requires new event types for vault add/remove; More classes to maintain | High | Over-engineered for this use case |
| **D: Listener pattern** | VaultManager emits callback, VaultInternalAPIImpl listens | Avoids adding EventEmitter to VaultManager | Adds coupling through callbacks; Non-standard pattern in codebase | Medium | Not recommended |

---

## Recommendation

**Use Approach A: VaultInternalAPIImpl + EventEmitter**

### Implementation Steps

1. **Add dependencies to VaultInternalAPIImpl**:
   - `eventEmitter: EventEmitter` - for emitting IndexChangeRequestEvent
   - `pathToNoteMap: PathToNoteMap` OR `workspaceSupporters: WorkspaceSupporters` - for getting notes to de-index

2. **Modify `register()` method**:
   ```kotlin
   // After vault is added:
   val vault = vaultManager.addVault(directory)

   // Emit index events for all note candidates
   val noteCandidates = vault.noteCandidateFiles()
   eventEmitter.enqueueEventForEmission(
     noteCandidates.map { file ->
       IndexChangeRequestEvent(
         filePath = file.path,
         intent = IndexIntent.TO_INDEX,
         extraDebugInfo = "vault_registered",
       )
     }
   )
   ```

3. **Modify `deregister()` method**:
   ```kotlin
   // BEFORE removing vault (need to get notes while vault is still registered):
   val notesToDeindex = pathToNoteMap.getNotes().filter { it.vault.directory == directory }

   // Remove vault
   val removedVault = vaultManager.removeVault(directory) ?: throw ...

   // Emit de-index events
   eventEmitter.enqueueEventForEmission(
     notesToDeindex.map { note ->
       IndexChangeRequestEvent(
         filePath = note.filePath,
         intent = IndexIntent.TO_DEINDEX,
         extraDebugInfo = "vault_deregistered",
       )
     }
   )
   ```

4. **Update ThorgKernelBuilder.kt** to pass new dependencies to VaultInternalAPIImpl

---

## Open Questions / Risks

1. **Ordering for deregister**: Must get notes BEFORE removing vault from VaultManager, otherwise `note.vault` comparison won't work. This is addressed in the implementation steps above.

2. **Large vaults**: For vaults with thousands of files, emitting thousands of events at once may cause memory pressure
   - **Mitigation**: EventSystem already handles batching and deduplication
   - **Monitor**: May need to batch in chunks if issues arise

3. **Testing**: Need integration tests for:
   - Vault registration triggers indexing of existing notes
   - Vault de-registration triggers de-indexing of vault notes
   - Partial failure scenarios

4. **File watcher coordination**: After vault registration, file watcher will also start watching the vault directory
   - This is actually beneficial: any files missed by initial indexing will be caught by file watcher
   - No conflict because events are deduplicated by file path

---

## Sources

| File | Description |
|------|-------------|
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt` | Target class for modification |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/vault/impl/VaultManagerImpl.kt` | Lower-level vault registry management |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/IndexChangeRequestEvent.kt` | Event definition |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventListener.kt` | Event handler |
| `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventIntegTest.kt` | Test patterns to follow |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/ManualFileChangesEventEmitter.kt` | Pattern for emitting events |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` | DI wiring location |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt` | Initialization order reference |
