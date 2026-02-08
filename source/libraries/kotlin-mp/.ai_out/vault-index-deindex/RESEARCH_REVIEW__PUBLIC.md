# Research Review: Vault Index/De-Index Feature

## Overall Assessment: **APPROVE**

The research is thorough, technically accurate, and provides a clear, actionable implementation path. The recommended approach (Approach A: VaultInternalAPIImpl + EventEmitter) aligns well with existing codebase patterns.

---

## Strengths

1. **Accurate technical analysis**: The research correctly identifies VaultInternalAPIImpl as the appropriate location for this logic, with proper justification based on SRP and existing patterns.

2. **Good use of existing infrastructure**: Leveraging `IndexChangeRequestEvent` and the existing event pipeline is the right choice - this avoids creating new mechanisms when proven ones exist.

3. **Comprehensive edge case coverage**: Race conditions, partial failures, and deduplication concerns are all addressed with references to existing mitigations.

---

## Critical Issues

None. The research is ready for implementation.

---

## Suggestions (Non-blocking)

**[SUGGESTION]** Clarify deregister ordering in implementation steps

- Issue: The implementation steps (section 3) show emitting de-index events AFTER `vaultManager.removeVault()`, but the "Open Questions" section correctly states notes must be retrieved BEFORE removal.
- Impact: Copy-paste of the code snippet could lead to bugs.
- Recommendation: Update the implementation snippet to show the correct order:
  ```kotlin
  // 1. BEFORE removing vault - get notes while vault is still registered
  val notesToDeindex = pathToNoteMap.getNotes().filter { ... }

  // 2. Remove vault
  val removedVault = vaultManager.removeVault(directory) ?: throw ...

  // 3. Emit de-index events
  eventEmitter.enqueueEventForEmission(notesToDeindex.map { ... })
  ```

**[SUGGESTION]** Add note about suspend function context

- Issue: `PathToNoteMap.getNotes()` is a suspend function, and the filtering/event emission will happen in a coroutine context.
- Impact: Minor - just helpful context for implementer.
- Recommendation: Consider noting that the implementation will naturally be async-safe since VaultInternalAPIImpl methods are already suspend functions.

**[SUGGESTION]** Specify eventEmitter type clarification

- Issue: Research mentions `EventEmitter` as the dependency type, but `EventSystem` implements `EventEmitter`.
- Impact: Implementer may wonder which to use.
- Recommendation: Already covered in private notes - consider adding to public doc that `EventSystem` (which implements `EventEmitter`) is the concrete type to pass.

---

## Missing Perspectives

None significant. The research considered:
- Multiple architectural approaches (4 options compared)
- Initialization order concerns
- Thread safety and deduplication
- Partial failure handling
- Testing strategy

Minor items that could be explored but are not blocking:
- Batch size limits for very large vaults (mentioned as "monitor if needed" - acceptable for initial implementation)
- Logging/observability for index operations (can be added later if needed)

---

## Technical Validation

I verified key claims from the research:

| Claim | Status | Evidence |
|-------|--------|----------|
| VaultInternalAPIImpl orchestrates vault lifecycle | Verified | `VaultInternalAPIImpl.kt` lines 46-100 show register/deregister with validation, root.md creation |
| VaultManagerImpl is lower-level, handles registry + persistence | Verified | `VaultManagerImpl.kt` - only deals with VaultRegistry and VaultConfigStore |
| IndexChangeRequestEvent is established pattern | Verified | `IndexChangeRequestEventIntegTest.kt` shows comprehensive test coverage |
| eventSystem available at VaultInternalAPIImpl creation | Verified | `ThorgKernelBuilder.kt` line 128 - passed via constructor, available at line 441 |
| pathToNoteMap created early | Verified | `ThorgKernelBuilder.kt` line 150 - created before VaultInternalAPIImpl |
| Note has vault and filePath properties | Verified | `Note.kt` lines 141, 171 |
| `vault.noteCandidateFiles()` returns `List<File>` | Verified | `Vault.kt` line 27, `VaultImpl.kt` line 37-40 |

---

## Verdict

**APPROVE**

The research provides a sound technical foundation for implementation. The recommended approach follows existing patterns, uses established infrastructure, and addresses relevant edge cases. The suggestions above are minor improvements that can be addressed during implementation or left as-is.

The implementation can proceed using the steps outlined in the research document.
