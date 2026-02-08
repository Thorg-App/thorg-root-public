# Vault Index/De-index Implementation Summary

## Changes Made

### 1. VaultInternalAPIImpl.kt
- Added imports for `PathToNoteMap`, `EventEmitter`, `IndexChangeRequestEvent`, and `IndexIntent`
- Added constructor parameters: `eventEmitter: EventEmitter` and `pathToNoteMap: PathToNoteMap`
- Modified `register()` to emit `IndexChangeRequestEvent(TO_INDEX)` for all note candidate files after vault registration
- Modified `deregister()` to:
  - Retrieve notes BEFORE calling `vaultManager.removeVault()` (critical ordering)
  - Emit `IndexChangeRequestEvent(TO_DEINDEX)` for all notes that belonged to the vault

### 2. ThorgKernelBuilder.kt
- Passed `eventEmitter = eventSystem` and `pathToNoteMap = pathToNoteMap` to `VaultInternalAPIImpl` constructor

### 3. VaultInternalAPI.kt
- Updated documentation for `register()` and `deregister()` methods to describe the indexing behavior

### 4. ProcessingDecider.kt (additional fix)
- Modified to always process de-index events regardless of vault status
- This was necessary because by the time de-index events are processed, the vault has already been removed from `vaultManager`

## Test Changes

### VaultRegistration_IntegTest.kt
- Added tests for indexing behavior on vault registration:
  - `THEN notes are indexed and searchable` - verifies single note is indexed
  - `AND multiple existing notes are all indexed` - verifies all notes are indexed
- Fixed existing tests to include required frontmatter fields (`created`, `updated`)

### VaultDeregistration_IntegTest.kt
- Added tests for de-indexing behavior on vault deregistration:
  - `THEN notes are de-indexed and NOT searchable` - verifies single note is de-indexed
  - `AND multiple notes are all de-indexed` - verifies all notes are de-indexed
  - `AND notes in other vaults remain indexed` - verifies isolation between vaults
- Added import for `createNewNote`
- Fixed test data to include required frontmatter fields

## Key Safety Consideration
In `deregister()`, notes MUST be retrieved BEFORE calling `vaultManager.removeVault()`. This is because:
1. We need the vault reference to filter notes by vault
2. After vault removal, we can no longer determine which notes belonged to that vault

## Files Modified
- `/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
- `/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
- `/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt`
- `/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/ProcessingDecider.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_IntegTest.kt`
