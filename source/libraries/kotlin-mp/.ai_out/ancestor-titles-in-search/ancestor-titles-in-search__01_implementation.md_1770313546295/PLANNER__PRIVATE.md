# PLANNER: Private Context - Ancestor Titles in Search

## Session Context

- Task: Implementation plan for "Ancestor Titles in Search" feature
- High-level design already reviewed and approved
- Planning session date: 2026-02-05

## Key Files Explored

### Core Interface/Implementation
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/NoteNameIndex.kt`
  - Interface with `notesForName`, `childrenOf`, `parentsOf`, `updateIndexWithNotes`
  - Anchor point: `anchor_point.z32HWWirlQcxpnmewEUxeeFg`

- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/NoteNameIndexImpl.kt`
  - Uses `Mutex` for thread safety
  - Has `rawLogic` for internal state access
  - Anchor point: `anchor_point.Va9TJFI9mtvhDd9Jkqn9a92R`

### Index Fields
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/data/IndexDocumentFieldName.kt`
  - Has comments about TITLE_WITH_ANCESTORS fields to add (lines 40-43)
  - Anchor point: `anchor_point.EJMmTPjCzeaUatgmS3gmN5nU.E`

- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt`
  - Data class with boost values
  - Anchor point: `anchor_point.LKmYoxFirStSZLUUDcAtyrFM.E`

### Event Processing
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL0.kt`
  - Key method: `processInternal()` - order matters for accessing previous state
  - Anchor point: `anchor_point.H2ZLd3TdlWDbYjarkAMQVNtA.E`

- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/ManualFileChangesEventEmitter.kt`
  - `emitFilesModified` queues TO_INDEX events
  - Anchor point: `anchor_point.VJRDYxrxFUXrNr1aUJv6Vuu2.E`

### Wiring
- `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
  - Long build() method with component wiring
  - Creates ManualFileChangesEventEmitter at line ~322
  - Need to find where FileChangeEventProcessorL0 is created

## Testing Patterns Observed

- `ThorgKernelDescribeSpec` at `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/describeSpec/ThorgKernelDescribeSpec.kt`
- Provides `kernel` property of type `ThorgKernelForTests`
- Use `kernel.awaitZeroOutstandingEventsWithoutDelay()` after note modifications
- Use `isIntegTestEnabled()` for config
- GIVEN/WHEN/THEN structure with describe/it

## Open Issues to Resolve

1. **RESOLVED - FileChangeEventProcessorL0 wiring**: Found at `Initializer.kt` line ~377. It's constructed inside the `FileChangeEventProcessorL1` creation.

2. **RESOLVED - ManualFileChangesEventEmitter availability**: Available via `internalObjects.manualFileChangesEventEmitter` in the `setupIndexUpdateListener` method.

3. **Anchor point generation**: Need clarification on ID generation process.

## Notes for Future Sessions

- The implementation is straightforward following existing patterns
- Key insight: Must call DescendentNotifierToReindex BEFORE updateFileToNoteMap() to access previous note state
- Multi-vault parent selection: same vault preferred for consistency
