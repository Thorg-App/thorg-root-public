package com.thorg.core.data.core.vault.impl

import com.thorg.core.Constants
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.RecentVaultsProvider
import com.thorg.core.data.core.vault.VaultGetter
import com.thorg.core.index.NoteIdIndexImpl
import com.thorg.core.index.getById
import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.core.visitHistory.impl.VisitHistoryServiceImpl
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class RecentVaultsProviderImpl(
  private val searchIndex: SearchIndex,
  private val visitHistoryService: VisitHistoryServiceImpl,
  private val noteIdIndex: NoteIdIndexImpl,
  private val vaultGetter: VaultGetter,
) : RecentVaultsProvider {
  override suspend fun getRecentlyUsedVaultsImperfectly(): List<Vault> {

    // Here we query for the note that could be currently in focus, but has not
    // yet written its focus event into visit history index/persistence as we
    // wait for FOCUS/UNFOCUS pair to write the event. However, this is important
    // to take into account as vault from the last focused note should be taken
    // into account of the vault choice.
    //
    // We are giving quite a small time out here as we're just waiting for the
    // event to get through the channel if there's any pending. And if it requires
    // adding the note into the index we would rather NOT get the newly focused note
    // then rather than slow down the whole process. As the choice of vaults
    // is imperfect anyway.
    val currentFocusedNoteOrNull = withTimeoutOrNull(100.milliseconds) {
      visitHistoryService.getNoteInFocus(Duration.INFINITE)
    }?.let { noteIdIndex.getById(it) }

    val recentNotes = mutableListOf<Note>()
    currentFocusedNoteOrNull?.let { recentNotes.add(it) }
    recentNotes.addAll(searchIndex.recentlyUsedNotes(Constants.Search.RECENTLY_USED_NOTES_QUERY_LIMIT))

    val allVaults = vaultGetter.getVaults()
    val registeredVaultNames = allVaults.map { it.name }.toSet()

    val vaultsFromRecentNotes = mutableListOf<Vault>()
    val seenVaultNames = mutableSetOf<String>()

    recentNotes.forEach { note ->
      val vaultName = note.vault.name

      // Only include vaults that are still registered
      if (vaultName in registeredVaultNames && vaultName !in seenVaultNames) {
        seenVaultNames.add(vaultName)
        vaultsFromRecentNotes.add(note.vault)
      }
    }

    val unseenVaults =
      allVaults
        .filter { vault ->
          !seenVaultNames.contains(vault.name)
        }.sortedBy { it.name }

    return vaultsFromRecentNotes + unseenVaults
  }
}
