# Implementation Plan: Fix Visit History with Deregister

## Summary

When deregistering a vault, if a note from that vault is currently in FOCUS in `VisitHistoryService`, the subsequent UNFOCUS event fails because the note has been de-indexed from `PathToNoteMap`. This plan adds a method to drop focus for notes belonging to a vault being deregistered, called before the de-indexing occurs.

## Approach

Add a new method `dropFocusForNotesInVault(directory: Directory)` to `VisitHistoryService` that removes pending visit events (FOCUS and subsequent events) for notes belonging to the specified vault from the internal buffer. This method will be called in `VaultInternalAPIImpl.deregister()` before emitting de-index events.

**Alternative considered**: Modifying the UNFOCUS handling to gracefully handle missing notes. Rejected because:
- It would mask legitimate errors
- The buffer should not contain stale data for deregistered vaults
- Clean state management is preferred over error tolerance

## Implementation Steps

### Step 1: Add New Interface Method to VisitHistoryService

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/VisitHistoryService.kt`

Add method to interface:
```kotlin
/**
 * Drops all pending visit events for notes belonging to the specified vault.
 *
 * This should be called BEFORE deregistering a vault to prevent errors
 * when processing subsequent UNFOCUS events for notes that will be de-indexed.
 *
 * Note: This does NOT persist any visit history - it simply clears the in-memory buffer.
 */
suspend fun dropFocusForNotesInVault(vaultDirectory: Directory)
```

### Step 2: Add Method to ResolvedPendingVisitEventProcessor Interface

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/ResolvedPendingVisitEventProcessor.kt`

Add:
```kotlin
/**
 * Removes all pending events from buffer for notes matching the predicate.
 */
suspend fun dropEventsMatching(predicate: (noteId: String) -> Boolean)
```

### Step 3: Implement in SequencedResolvedPendingVisitEventProcessor

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/SequencedResolvedPendingVisitEventProcessor.kt`

Add:
```kotlin
override suspend fun dropEventsMatching(predicate: (noteId: String) -> Boolean) {
  singleIterationProcessor.dropEventsMatching(predicate)
}
```

### Step 4: Implement in SingleIterationProcessor

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/SingleIterationProcessor.kt`

Add:
```kotlin
suspend fun dropEventsMatching(predicate: (noteId: String) -> Boolean) {
  mutex.withLock {
    visitSequenceBuffer.removeAll { event -> predicate(event.noteId) }
  }
}
```

### Step 5: Implement in VisitHistoryServiceImpl

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/VisitHistoryServiceImpl.kt`

Needs `NoteIdIndex` injection (already present). Add:
```kotlin
override suspend fun dropFocusForNotesInVault(vaultDirectory: Directory) {
  // First, await any pending unresolved events to be processed
  unresolvedPendingVisitEventProcessor.await(5.seconds)

  // Get all note IDs belonging to this vault
  // Using noteIdIndex to look up notes and check vault membership
  resolvedScheduler.dropEventsMatching { noteId ->
    val note = noteIdIndex.getById(noteId)
    note?.vault?.directory?.path?.absoluteNormalizedPathStr == vaultDirectory.path.absoluteNormalizedPathStr
  }

  out.debug("dropped_focus_for_vault_deregistration") {
    listOf(Val(vaultDirectory, ValType.DIRECTORY))
  }
}
```

**Note**: Need to add `noteIdIndex` property access. Looking at constructor, it's passed but only used for persistence. Need to store reference.

### Step 6: Update VisitHistoryServiceImpl Constructor

Store `noteIdIndex` as property for use in `dropFocusForNotesInVault`:
```kotlin
class VisitHistoryServiceImpl(
  ...
  private val noteIdIndex: NoteIdIndex,  // Store as property
  ...
)
```

### Step 7: Wire in VaultInternalAPIImpl

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`

1. Add `visitHistoryService: VisitHistoryService` to constructor
2. In `deregister()`, add call BEFORE retrieving notes to deindex:

```kotlin
override suspend fun deregister(directory: Directory): Vault {
  out.info("deregistering_vault", Val(directory, ValType.DIRECTORY))

  // Drop any focused notes for this vault BEFORE de-indexing
  // This prevents UNFOCUS errors when the note data is removed
  visitHistoryService.dropFocusForNotesInVault(directory)

  // IMPORTANT: Retrieve notes BEFORE removing vault (need vault reference for filtering)
  val notesToDeindex = pathToNoteMap.getNotes().filter { note ->
    note.vault.directory.path.absoluteNormalizedPathStr == directory.path.absoluteNormalizedPathStr
  }
  // ... rest of method
}
```

### Step 8: Update Wiring in ThorgKernelBuilder

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

At line ~441, add `visitHistoryService` parameter to `VaultInternalAPIImpl` constructor:
```kotlin
val vaultInternalApi = VaultInternalAPIImpl(
  vaultManager = vaultManager,
  validator = vaultRegistrationValidator,
  noteIdGenerator = NoteIDGeneratorImpl(),
  nowProvider = nowProvider,
  yamlMapper = yamlMapper,
  recentVaultsProvider = recentVaultsProvider,
  directoryWorkspace = directoryWorkspace,
  eventEmitter = eventSystem,
  pathToNoteMap = pathToNoteMap,
  visitHistoryService = visitHistoryService,  // NEW
  outFactory = outFactory,
)
```

Note: `visitHistoryService` is already created earlier in the builder (line ~254), so it's available for injection.

### Step 9: Add Test Extension Function

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCoreTestTools/src/commonMain/kotlin/com/thorg/core/visitHistory/VisitHistoryServiceTestExtensions.kt`

Add:
```kotlin
/**
 * Focuses a note WITHOUT sending UNFOCUS, leaving it in FOCUS state.
 * Used for testing scenarios that need a note to remain focused.
 *
 * Uses polling to await focus being processed, not blind delay.
 */
suspend fun VisitHistoryService.focusNoteForTestWithoutUnfocus(note: Note) {
  require(this.getConfig().minVisitationMillis() == 0L) {
    "This test extension function requires minVisitationMillis to be 0, while it is [${
      this.getConfig().minVisitationMillis()
    }]"
  }

  // Delay at the beginning to ensure timestamp ordering,
  // similar to the existing visitForTest extension.
  delay(1)

  this.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      note.filePath,
      VisitAction.FOCUS,
      System.currentTimeMillis(),
    ),
  )

  // Await until focus is processed using polling (not blind delay)
  // Poll with short delays until focus is observed
  val maxAttempts = 100
  var attempts = 0
  while (attempts < maxAttempts) {
    val focused = this.getNoteInFocus(1.seconds)
    if (focused?.value == note.id) {
      return
    }
    delay(10)
    attempts++
  }

  throw IllegalStateException("Timed out waiting for note [${note.id}] to be in focus")
}
```

Note: Using polling with delay instead of `AsgardAwaitility` because the extension is in `commonMain` and `AsgardAwaitility` is JVM-only (uses Java's awaitility library).

### Step 10: Write Failing Integration Test

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_IntegTest.kt`

Add new test in `GIVEN vault with indexed notes` section:

```kotlin
it("AND focused note belongs to vault THEN deregistration succeeds without error") {
  // GIVEN - register a vault with notes
  val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-focus-deregister-test")
  vaultDir.mkdirs()

  // Create root.md
  val rootMdFile = vaultDir.resolve("root.md")
  rootMdFile.writeText("""
    ---
    id: vault-focus-deregister-root
    title: root
    created: 1700000000000
    updated: 1700000000000
    ---

  """.trimIndent())

  // Create a note file
  val noteFile = vaultDir.resolve("focused-note-to-deregister.md")
  noteFile.writeText("""
    ---
    id: focused-note-deregister-id
    title: Focused Note To Deregister
    created: 1700000000000
    updated: 1700000000000
    ---

    This note will be focused then vault deregistered.
  """.trimIndent())

  // Register and wait for indexing
  kernel.api.vault.register(vaultDir)
  kernel.awaitZeroOutstandingEventsWithoutDelay()

  // Get the note and FOCUS it (without unfocus)
  val note = kernel.asserter.assertOneAndOnlyOneNoteName("focused-note-to-deregister")
  kernel.visitHistoryService.focusNoteForTestWithoutUnfocus(note)

  // Verify it's focused
  val focusedNoteId = kernel.visitHistoryService.getNoteInFocus(5.seconds)
  focusedNoteId?.value shouldBe note.id

  // WHEN - deregister the vault (should NOT throw)
  kernel.api.vault.deregister(vaultDir)
  kernel.awaitZeroOutstandingEventsWithoutDelay()

  // THEN - no exception was thrown, focus is cleared
  val focusedAfter = kernel.visitHistoryService.getNoteInFocus(1.seconds)
  focusedAfter shouldBe null

  // AND - note is de-indexed
  kernel.asserter.assertNoNoteName("focused-note-to-deregister")
}
```

### Step 11: Create CLAUDE.md Near VisitHistoryService

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/CLAUDE.md`

Check if exists and update (or create):
```markdown
- External documentation in hierarchy of [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby)
- Test extensions available in: `thorgCoreTestTools/.../visitHistory/VisitHistoryServiceTestExtensions.kt`
  - `visitForTest(note)`: Focus + Unfocus a note
  - `focusNoteForTestWithoutUnfocus(note)`: Focus a note and leave it focused (for testing focus-related scenarios)
```

## Dependencies & Sequencing

1. **Sequential (must be in order)**:
   - Step 1 (interface) -> Step 2-6 (implementations) -> Step 7-8 (wiring) -> Step 10 (test)
   - Step 9 (test extension) must be before Step 10 (test)

2. **Can be parallel**:
   - Steps 2-6 can be done together once Step 1 is done
   - Step 9 and Step 11 can be done in parallel

## Testing Strategy

1. **Failing test first** (Step 10): Write the integration test BEFORE implementing the fix. Verify it fails with the expected error.

2. **Run test after implementation**: After all steps complete, run the test to verify it passes.

3. **Run existing tests**: Ensure no regressions by running:
   ```bash
   ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.vault.VaultDeregistration_IntegTest"
   ```

4. **Run broader visit history tests**:
   ```bash
   ./gradlew thorgCore:jvmTest --tests "com.thorg.core.visitHistory.*"
   ```

## Documentation Updates

1. **CLAUDE.md** near VisitHistoryService (Step 11)
2. KDoc on new method in interface (Step 1)
3. No changes to thorg notes needed (implementation detail)

## Open Questions

1. **Await timeout**: Should `dropFocusForNotesInVault` use configurable timeout for awaiting unresolved events? Current plan uses 5 seconds hardcoded - may want to make configurable.

2. **Edge case**: What if `noteIdIndex.getById()` returns null for a note ID in the buffer? This could happen if note was already removed. Current implementation handles this safely (returns false from predicate).

## Risks & Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Race condition: de-index happens between getting focused note and calling drop | Low - timing window is small | Ensure `dropFocusForNotesInVault` is called BEFORE any de-indexing logic |
| Performance: looking up each note ID in buffer via index | Low - buffer typically small | Buffer is bounded, vault deregistration is rare operation |
| Missing wire-up injection | Build failure | Compiler will catch missing dependency |

## Implementation Checklist

- [ ] Step 1: Add `dropFocusForNotesInVault` to `VisitHistoryService` interface
- [ ] Step 2: Add `dropEventsMatching` to `ResolvedPendingVisitEventProcessor` interface
- [ ] Step 3: Implement in `SequencedResolvedPendingVisitEventProcessor`
- [ ] Step 4: Implement in `SingleIterationProcessor`
- [ ] Step 5: Implement in `VisitHistoryServiceImpl`
- [ ] Step 6: Update `VisitHistoryServiceImpl` constructor to store `noteIdIndex`
- [ ] Step 7: Wire `visitHistoryService` into `VaultInternalAPIImpl`
- [ ] Step 8: Update kernel wire-up to inject `visitHistoryService`
- [ ] Step 9: Add `focusNoteForTestWithoutUnfocus` test extension
- [ ] Step 10: Write failing integration test, then verify it passes after implementation
- [ ] Step 11: Update/create CLAUDE.md near VisitHistoryService
