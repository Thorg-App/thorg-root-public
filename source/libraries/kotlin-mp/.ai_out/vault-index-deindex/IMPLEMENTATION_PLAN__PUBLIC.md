# Implementation Plan: Vault Index/De-Index Feature

## Summary

Extend `VaultInternalAPIImpl` to trigger indexing when a vault is registered and de-indexing when a vault is de-registered. This uses the existing `IndexChangeRequestEvent` mechanism with `EventEmitter` to asynchronously queue indexing operations. The change follows established patterns already present in the codebase (e.g., `ManualFileChangesEventEmitter`, `EnsureNoteIndexedLogic`).

## Approach

**Selected: VaultInternalAPIImpl + EventEmitter** (Approach A from research)

The implementation adds two new dependencies to `VaultInternalAPIImpl`:
1. `eventEmitter: EventEmitter` - for emitting `IndexChangeRequestEvent` events
2. `pathToNoteMap: PathToNoteMap` - for retrieving existing notes during de-indexing

This approach:
- Follows existing patterns (see `ManualFileChangesEventEmitter` at line 16-17)
- Uses established event infrastructure (`IndexChangeRequestEvent`, `IndexChangeRequestEventListener`)
- Maintains SRP - `VaultManager` remains focused on registry/persistence
- Aligns with the "eventually consistent" model used by file watching

**Alternatives Considered:**
- Adding EventEmitter to VaultManagerImpl - violates SRP
- Creating separate VaultIndexingService - over-engineered for this use case

---

## Implementation Steps

### Step 1: Add Dependencies to VaultInternalAPIImpl

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`

**Lines 34-43** - Modify constructor to add new dependencies:

```kotlin
class VaultInternalAPIImpl(
  private val vaultManager: VaultManager,
  private val validator: VaultRegistrationValidator,
  private val noteIdGenerator: NoteIdGenerator,
  private val nowProvider: NowProvider,
  private val yamlMapper: YamlMapper,
  private val recentVaultsProvider: RecentVaultsProvider,
  private val directoryWorkspace: DirectoryWorkspace,
  private val eventEmitter: EventEmitter,         // NEW
  private val pathToNoteMap: PathToNoteMap,       // NEW
  outFactory: OutFactory,
) : VaultInternalAPI {
```

**Add imports** (near existing imports at lines 1-27):
```kotlin
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
```

---

### Step 2: Modify register() to Emit Indexing Events

**File:** Same as Step 1
**Lines 46-83** - Modify the `register()` method:

After line 71 (`val vault = vaultManager.addVault(directory)`), before the logging at line 73, insert:

```kotlin
    val vault = vaultManager.addVault(directory)

    // Emit index events for all note candidate files in the newly registered vault
    val noteCandidates = vault.noteCandidateFiles()
    if (noteCandidates.isNotEmpty()) {
      eventEmitter.enqueueEventForEmission(
        noteCandidates.map { file ->
          IndexChangeRequestEvent(
            filePath = file.path,
            intent = IndexIntent.TO_INDEX,
            extraDebugInfo = "vault_registered",
          )
        },
      )
      out.debug("emitted_index_events_for_vault_registration") {
        listOf(
          Val(directory, ValType.DIRECTORY),
          Val(noteCandidates.size, ValType.COUNT),
        )
      }
    }

    out.info(
      "vault_registered",
      // ... existing code
```

---

### Step 3: Modify deregister() to Emit De-Indexing Events

**File:** Same as Step 1
**Lines 85-100** - Modify the `deregister()` method:

The critical ordering requirement: notes MUST be retrieved BEFORE removing the vault from VaultManager.

Replace lines 85-100 with:

```kotlin
  override suspend fun deregister(directory: Directory): Vault {
    out.info(
      "deregistering_vault",
      Val(directory, ValType.DIRECTORY),
    )

    // IMPORTANT: Retrieve notes BEFORE removing vault (need vault reference for filtering)
    val notesToDeindex = pathToNoteMap.getNotes().filter { note ->
      note.vault.directory.path.absoluteNormalizedPathStr == directory.path.absoluteNormalizedPathStr
    }

    val removedVault = vaultManager.removeVault(directory)
      ?: throw VaultNotRegisteredException(directory)

    // Emit de-index events for all notes that belonged to this vault
    if (notesToDeindex.isNotEmpty()) {
      eventEmitter.enqueueEventForEmission(
        notesToDeindex.map { note ->
          IndexChangeRequestEvent(
            filePath = note.filePath,
            intent = IndexIntent.TO_DEINDEX,
            extraDebugInfo = "vault_deregistered",
          )
        },
      )
      out.debug("emitted_deindex_events_for_vault_deregistration") {
        listOf(
          Val(directory, ValType.DIRECTORY),
          Val(notesToDeindex.size, ValType.COUNT),
        )
      }
    }

    out.info(
      "vault_deregistered",
      Val(directory, ValType.DIRECTORY),
    )

    return removedVault
  }
```

---

### Step 4: Update ThorgKernelBuilder to Pass New Dependencies

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

**Lines 441-450** - Modify VaultInternalAPIImpl instantiation:

```kotlin
    val vaultInternalApi = VaultInternalAPIImpl(
      vaultManager = vaultManager,
      validator = vaultRegistrationValidator,
      noteIdGenerator = NoteIDGeneratorImpl(),
      nowProvider = nowProvider,
      yamlMapper = yamlMapper,
      recentVaultsProvider = recentVaultsProvider,
      directoryWorkspace = directoryWorkspace,
      eventEmitter = eventSystem,      // NEW - EventSystem implements EventEmitter
      pathToNoteMap = pathToNoteMap,   // NEW - already available at line 150
      outFactory = outFactory,
    )
```

Note: Both `eventSystem` (line 128) and `pathToNoteMap` (line 150) are already available in scope and created before the `VaultInternalAPIImpl` instantiation point.

---

### Step 5: Update VaultInternalAPI Interface Documentation

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt`

Update the KDoc for `register()` and `deregister()` methods to document the async indexing behavior.

**Lines 15-27** - Update `register()` documentation:

```kotlin
  /**
   * Registers a directory as a vault.
   *
   * If the directory does not exist, it will be created.
   * If root.md does not exist, it will be created with a generated id.
   * If root.md exists but is malformed (missing id), throws [com.thorg.core.exception.VaultRootMdMalformedException].
   *
   * After successful registration, [IndexChangeRequestEvent] events are emitted for all
   * note candidate files in the vault, triggering asynchronous indexing. Use
   * [com.thorg.core.orchestration.events.EventSystem.awaitZeroOutstandingEventsNoMinDelay]
   * to wait for indexing to complete if needed.
   *
   * @param directory The directory to register as a vault
   * @return The registration result containing the vault and whether root.md was created
   * @throws com.thorg.core.exception.VaultAlreadyExistsException if a vault already exists at this path
   * @throws com.thorg.core.exception.VaultRootMdMalformedException if root.md exists but is malformed
   */
  suspend fun register(directory: Directory): VaultRegistrationResult
```

**Lines 29-37** - Update `deregister()` documentation:

```kotlin
  /**
   * De-registers a vault from the workspace.
   *
   * Removes the vault from the workspace configuration without deleting any files on disk.
   *
   * After successful de-registration, [IndexChangeRequestEvent] events are emitted for all
   * notes that belonged to this vault, triggering asynchronous de-indexing. Use
   * [com.thorg.core.orchestration.events.EventSystem.awaitZeroOutstandingEventsNoMinDelay]
   * to wait for de-indexing to complete if needed.
   *
   * @param directory The directory of the vault to de-register
   * @return The removed vault
   * @throws com.thorg.core.exception.VaultNotRegisteredException if no vault was registered at that path
   */
  suspend fun deregister(directory: Directory): Vault
```

---

## Files to Modify

| File | Changes |
|------|---------|
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt` | Add imports, add constructor parameters, modify `register()` and `deregister()` methods |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` | Pass `eventSystem` and `pathToNoteMap` to `VaultInternalAPIImpl` constructor |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt` | Update KDoc to document async indexing behavior |

---

## Testing Strategy

### Unit Tests

Create new unit test file:
`thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImplTest.kt`

Test cases:
1. `register()` emits `IndexChangeRequestEvent(TO_INDEX)` for each note candidate file
2. `register()` emits no events when vault directory is empty
3. `deregister()` emits `IndexChangeRequestEvent(TO_DEINDEX)` for each existing note in vault
4. `deregister()` emits no events when vault has no indexed notes
5. `deregister()` retrieves notes BEFORE vault removal (verify ordering)

Use mocks for:
- `EventEmitter` - verify `enqueueEventForEmission()` calls
- `PathToNoteMap` - provide canned note lists
- `VaultManager` - verify call order and return test vaults

### Integration Tests

Extend existing integration tests:

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt`

Add test cases in new describe block:

```kotlin
describe("GIVEN vault with existing notes") {
  describe("WHEN registering vault") {
    it("THEN notes are indexed and searchable") {
      // Create vault directory with note files BEFORE registration
      // Register vault
      // awaitZeroOutstandingEventsWithoutDelay()
      // Assert notes appear in search index / noteNameIndex
    }
  }
}
```

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_IntegTest.kt`

Add test cases in new describe block:

```kotlin
describe("GIVEN vault with indexed notes") {
  describe("WHEN deregistering vault") {
    it("THEN notes are de-indexed and NOT searchable") {
      // Register vault with notes
      // awaitZeroOutstandingEventsWithoutDelay()
      // Verify notes are indexed
      // Deregister vault
      // awaitZeroOutstandingEventsWithoutDelay()
      // Assert notes are no longer in index
    }
  }
}
```

### Test Execution Commands

```bash
# Run single test class (unit test)
export ASGARD_RUN_INTEG_TESTS=false && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.impl.internalApi.VaultInternalAPIImplTest"

# Run integration tests
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.vault.VaultRegistration_IntegTest"
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.vault.VaultDeregistration_IntegTest"
```

---

## Documentation Updates

1. **VaultInternalAPI.kt** - KDoc updates (covered in Step 5)
2. **VaultInternalAPIImpl.kt** - Class-level KDoc is already accurate; no update needed

No new thorg notes required - the implementation follows existing patterns documented in:
- `[EventSystem](thorg://notes/bq4hjsfr9y19rooqxennxdu)`
- `[ManualFileChangesEventEmitter](thorg://notes/jgy5947ljlf1iss96tmtlrxjs)`

---

## Dependencies and Sequencing

```
Step 1 (Add dependencies) ─────┬──► Step 4 (Update ThorgKernelBuilder)
                               │
Step 2 (Modify register()) ────┤
                               │
Step 3 (Modify deregister()) ──┤
                               │
Step 5 (Update docs) ──────────┘

Integration tests depend on: All steps complete
Unit tests depend on: Steps 1-3 complete
```

**Parallelizable:**
- Steps 2 and 3 can be done in parallel
- Step 5 can be done in parallel with implementation

**Sequential requirements:**
- Step 1 must complete before Steps 2, 3, 4
- Step 4 must follow Step 1 (depends on constructor signature)
- All implementation steps before integration tests

---

## Verification Checklist

- [ ] `VaultInternalAPIImpl` compiles with new dependencies
- [ ] `ThorgKernelBuilder` compiles with updated constructor call
- [ ] Unit tests pass: `VaultInternalAPIImplTest`
- [ ] Existing unit tests pass: `VaultManagerImplTest`, `VaultRegistrationValidatorTest`
- [ ] Integration test: registering vault with existing notes indexes them
- [ ] Integration test: de-registering vault de-indexes its notes
- [ ] Existing integration tests pass: `VaultRegistration_IntegTest`, `VaultDeregistration_IntegTest`
- [ ] `IndexChangeRequestEventIntegTest` still passes (no regression)
- [ ] No WARN or ERROR logs in test runs
- [ ] Full build passes: `./gradlew buildLibs`

---

## Risks and Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Large vaults cause memory pressure from many events | Low | Medium | EventSystem already handles batching; monitor in production. Can add chunking later if needed. |
| Race condition: notes retrieved then vault removed before events emitted | Very Low | Low | Events are queued synchronously in same suspend function; no interleaving possible. |
| Partial indexing failure | Low | Low | Follows "eventually consistent" model - file watcher will catch missed files. |
| De-indexing notes that moved to another vault | N/A | N/A | Notes are filtered by vault directory path, not vault object reference. Path comparison handles this correctly. |

---

## Open Questions

None - all questions from research have been resolved:

1. **Ordering for deregister**: Addressed - notes retrieved BEFORE vault removal
2. **EventEmitter vs EventSystem**: Use `EventEmitter` interface type; `EventSystem` implements it
3. **PathToNoteMap availability**: Confirmed available at line 150 of ThorgKernelBuilder, before VaultInternalAPIImpl creation at line 441
