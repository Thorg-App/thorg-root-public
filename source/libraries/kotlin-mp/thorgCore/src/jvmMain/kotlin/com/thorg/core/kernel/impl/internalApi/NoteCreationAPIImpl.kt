package com.thorg.core.kernel.impl.internalApi

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.thorg.core.data.InternalByPathFindObjects
import com.thorg.core.data.InternalMutationObjects
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.RecentVaultsProvider
import com.thorg.core.exception.NoteCreationFailedException
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.kernel.data.internalApi.note.creation.CreateNoteRequest
import com.thorg.core.kernel.data.internalApi.note.creation.GetSortedVaultsForNoteCreationRequest
import com.thorg.core.kernel.internalApi.NoteCreationAPI
import com.thorg.core.kernel.logic.noteCreation.IsNoteEligibleForCreationLogic
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityResult
import com.thorg.core.noteName.NoteNameUtil

class NoteCreationAPIImpl(
  internalMutationObjects: InternalMutationObjects,
  internalByPathFindObjects: InternalByPathFindObjects,
  val recentVaultsProvider: RecentVaultsProvider,
  val noteNameIndex: NoteNameIndex,
  private val eligibilityLogic: IsNoteEligibleForCreationLogic,
) : NoteCreationAPI {
  private val noteMutator = internalMutationObjects.noteMutator
  private val vaultFinder = internalByPathFindObjects.vaultFinder

  override suspend fun createNote(createNoteRequest: CreateNoteRequest): Note {
    val noteName = createNoteRequest.noteName
    val vault = vaultFinder.find(createNoteRequest.vaultPath)

    // Check eligibility for creation in target vault
    when (val result = eligibilityLogic.checkEligibilityForVault(noteName, vault)) {
      is NoteCreationEligibilityResult.Eligible -> { /* proceed */ }
      is NoteCreationEligibilityResult.InvalidFileName ->
        throw NoteCreationFailedException(
          MessageWithValues(
            "Invalid note name: ${result.reason}",
            Val(noteName, ValType.NOTE_NAME),
          ),
        )
      is NoteCreationEligibilityResult.NoteAlreadyExistsInVault ->
        throw NoteCreationFailedException(
          MessageWithValues(
            "Note already exists in vault",
            Val(noteName, ValType.NOTE_NAME),
            Val(result.vaultName, ValType.VAULT_NAME),
          ),
        )
      is NoteCreationEligibilityResult.NoteAlreadyExists ->
        // This case won't occur from checkEligibilityForVault, but needed for exhaustiveness
        throw NoteCreationFailedException(
          MessageWithValues(
            "Note already exists",
            Val(noteName, ValType.NOTE_NAME),
          ),
        )
    }

    // Create the note
    return noteMutator.createNewNote(
      noteName = noteName,
      rawNoteContent = "",
      optionalFrontMatter = FrontMatter.empty(),
      vault = vault,
    )
  }

  /**
   * Returns vaults sorted by relevance for creating a new note.
   *
   * Strategy:
   * 1. If the note has parent/ancestor notes, prefer vaults containing those notes (closest ancestor first)
   * 2. Otherwise, order all vaults by recent note visit activity
   */
  override suspend fun getSortedVaultForCreation(request: GetSortedVaultsForNoteCreationRequest): List<Vault> {
    // Step 1: Walk up the hierarchy starting from parent to find any ancestor notes
    // WHY: Prefer vaults containing closer ancestors (parent before grandparent)
    //
    // We will filter out the stubs here as stubs do not represent real notes,
    // and when we create a stub we assign a single Vault to it. However,
    // that stub could have had multiple real parents, across multiple vaults.
    // Hence, if we included stubs we would mask the use case where
    // another ancestor of the stub could win.
    var currentAncestorName = NoteNameUtil.generateParentNoteName(request.noteName)
    while (currentAncestorName != null) {
      val ancestorNotes =
        noteNameIndex
          .notesForName(currentAncestorName.lowercase())
          .filter { !it.isStub }

      if (ancestorNotes.isNotEmpty()) {
        return orderVaultsByNoteRecency(ancestorNotes)
      }

      currentAncestorName = NoteNameUtil.generateParentNoteName(currentAncestorName)
    }

    return recentVaultsProvider.getRecentlyUsedVaultsImperfectly()
  }

  private suspend fun orderVaultsByNoteRecency(ancestorNotes: List<Note>): List<Vault> {
    // WHY pair-based approach: lastVisitedMillis() is a suspend function that may involve I/O.
    // Call it once per note (O(n)) rather than during each sort comparison (O(n log n)).
    val sortedNotes =
      ancestorNotes
        .map { it to it.lastVisitedMillis() }
        .sortedByDescending { (_, timestamp) -> timestamp }
        .map { (note, _) -> note }

    val vaultsFromNotes = sortedNotes.map { it.vault }.distinctBy { it.directory.path }

    val recentVaults = recentVaultsProvider.getRecentlyUsedVaultsImperfectly()
    val remainingVaults =
      recentVaults.filter { vault ->
        vaultsFromNotes.none { it.name == vault.name }
      }

    return vaultsFromNotes + remainingVaults
  }
}
