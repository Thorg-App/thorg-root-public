# Research Review - Private Notes

## Validation Details

### Files Examined

1. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
   - Confirmed current constructor dependencies (lines 34-43)
   - Confirmed register() and deregister() methods exist and are suitable for extension

2. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/vault/impl/VaultManagerImpl.kt`
   - Confirmed low-level, no EventEmitter, correct SRP boundary

3. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/IndexChangeRequestEvent.kt`
   - Confirmed event structure matches research description

4. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventListener.kt`
   - Confirmed listener routes to FileChangeStagingArea

5. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/PathToNoteMap.kt`
   - Confirmed `getNotes(): List<Note>` method exists (line 60)
   - Thread-safe annotation present

6. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventIntegTest.kt`
   - Comprehensive test patterns available for reference
   - Confirmed deduplication behavior tested

7. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
   - eventSystem: line 128 (constructor parameter)
   - pathToNoteMap: line 150 (created in build())
   - VaultInternalAPIImpl: lines 441-450 (created after both are available)

8. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Note.kt`
   - val vault: Vault (line 141)
   - val filePath: FilePath (line 171)

9. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Vault.kt`
   - noteCandidateFiles(): List<File> (line 27)

10. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/vault/impl/VaultImpl.kt`
    - noteCandidateFiles() implementation (lines 37-40) - scans directory for markdown files

## Minor Discrepancy Found

The implementation snippet in section "3. Modify `deregister()` method" shows:
```kotlin
// BEFORE removing vault (need to get notes while vault is still registered):
val notesToDeindex = pathToNoteMap.getNotes().filter { it.vault.directory == directory }
```

But the actual comparison should use the absolute path string comparison as noted in the private research notes:
```kotlin
note.vault.directory.absoluteNormalizedPathStr == directory.absoluteNormalizedPathStr
```

This is because Directory equality might not work as expected (object identity vs path equality). The private notes have the correct approach.

## Implementation Ready

All prerequisites are in place:
- EventSystem is injectable (already a constructor param to ThorgKernelBuilder)
- PathToNoteMap is available at the right time
- VaultInternalAPIImpl is the appropriate extension point
- Test infrastructure exists for integration testing

## Potential Follow-up

For future consideration (not blocking):
- Consider whether file watcher should be paused during vault add to avoid duplicate events
  - Current analysis: Not needed due to deduplication in FileChangeStagingArea
- Consider batch chunking for very large vaults (10k+ files)
  - Current analysis: Monitor first, optimize if needed
