# Plan Reviewer Private Notes

## Review Session: 2026-01-15

### Files Validated

1. **VaultInternalAPIImpl.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
   - Current constructor: lines 34-43 (7 params + outFactory)
   - `register()` method: lines 46-83
   - `deregister()` method: lines 85-100
   - Plan accurately describes current state

2. **PathToNoteMap.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/PathToNoteMap.kt`
   - `getNotes(): List<Note>` exists at line 60
   - Interface is `@ThreadSafe`

3. **EventSystem.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventSystem.kt`
   - `EventEmitter` interface defined lines 9-28
   - `EventSystem extends EventEmitter` - line 36-38
   - `enqueueEventForEmission(events: List<Event>)` at line 27

4. **ThorgKernelBuilder.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
   - `eventSystem: EventSystem` - constructor param line 128
   - `pathToNoteMap` created at line 150
   - `VaultInternalAPIImpl` instantiation at lines 441-450
   - Both dependencies available before VaultInternalAPIImpl creation

5. **VaultInternalAPI.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt`
   - Note the typo in path: `itnernalApi` (not `internalApi`)
   - Plan correctly uses this path

6. **IndexChangeRequestEvent.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/IndexChangeRequestEvent.kt`
   - Constructor: `(filePath: FilePath, intent: IndexIntent, extraDebugInfo: String? = null)`
   - Matches plan's usage

7. **Vault.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Vault.kt`
   - `noteCandidateFiles(): List<File>` at line 27
   - `directory: Directory` at line 15

8. **Note.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Note.kt`
   - `vault: Vault` at line 141
   - `filePath: FilePath` at line 171

9. **IndexIntent.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/IndexIntent.kt`
   - `TO_INDEX` and `TO_DEINDEX` values confirmed

10. **File.kt** - `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/file/File.kt`
    - `path: FilePath` at line 25
    - So `file.path` returns `FilePath` as used in plan

### Integration Test Files

Both exist:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_IntegTest.kt`

### Open Questions for Implementation

1. **Directory equality**: Should verify if `Directory` class has proper equals() that uses normalized path comparison. If so, the deregister filter could be simplified from:
   ```kotlin
   note.vault.directory.path.absoluteNormalizedPathStr == directory.path.absoluteNormalizedPathStr
   ```
   to:
   ```kotlin
   note.vault.directory == directory
   ```

2. **Logging level**: Plan uses `debug` for event emission counts. Consider if `info` would be more appropriate for operational visibility.

### Potential Future Improvements (Not blocking)

1. Consider adding an `@AnchorPoint` to the new indexing logic for documentation reference
2. The `itnernalApi` typo in package name could be fixed in a separate cleanup PR
3. Consider metrics emission for observability dashboards

### Review Confidence: HIGH

All critical paths validated. No blockers found. Plan is implementable as-is.
