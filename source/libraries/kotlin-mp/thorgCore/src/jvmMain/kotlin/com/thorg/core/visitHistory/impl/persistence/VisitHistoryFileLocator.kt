package com.thorg.core.visitHistory.impl.persistence

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.ThorgUsername
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultIdProvider
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.visitHistory.data.VisitFileNameUtil
import com.thorg.core.visitHistory.data.VisitFilesForNote

/**
 * [Visit History file Location](thorg://notes/cqgcad6pqaiwysbesyijq4n)
 *
 * Responsible for locating visit history files.
 *  */
@AnchorPoint("anchor_point.IEg0FX995sL6plSzWEEniHwz")
class VisitHistoryFileLocator(
  val homeThorgDirectory: HomeThorgDirectory,
  val vaultIdProvider: VaultIdProvider,
  val thorgUsername: ThorgUsername,
  var machineName: MachineName,
  val outFactory: OutFactory,
) {
  val outForVisitFile = outFactory.getOutForClass(VisitHistoryFile::class)

  /**
   * [Visit History file Location](thorg://notes/cqgcad6pqaiwysbesyijq4n)
   *
   * Retrieves the visit history file for the specific vault for the current
   * [User Identifier](thorg://notes/dd4urkuda2k0u9y4g2shz0u)*/
  suspend fun getVisitFile(note: Note): VisitHistoryFile =
    VisitHistoryFile(
      getUserVisitDirForVault(note.vault)
        .resolveDirectory(this.machineName.name)
        .resolve(VisitFileNameUtil.getFileNameForNoteId(note.id)),
      note.id,
      outForVisitFile,
    )

  /**
   * [Visit History file Location](thorg://notes/cqgcad6pqaiwysbesyijq4n)
   *
   * Directory structure: `$HOME/.thorg/usr/{username}/qc/h/vh2/{vaultId}/`
   * Uses "vh2" (visit history v2) directory.
   */
  private suspend fun getUserVisitDirForVault(vault: Vault): Directory =
    this.homeThorgDirectory
      .resolveDirectory("usr")
      .resolveDirectory(this.thorgUsername.username)
      .resolveDirectory("qc")
      .resolveDirectory("h")
      .resolveDirectory("vh2")
      .resolveDirectory(vaultIdProvider.getVaultId(vault, true).id)

  suspend fun getVisitFilesByNoteId(vaults: List<Vault>): Map<NoteId, VisitFilesForNote> {
    // We will want to collect all visit events for the user across all vaults,
    // across all notes that contain visit history.

    // These will have machine dirs under them.
    val userVisitDirs = vaults.map { getUserVisitDirForVault(it) }

    val visitFilesByNoteId =
      userVisitDirs
        .filter { it.exists() }
        .map { it.listFilesRecursively(shouldIncludeHidden = false) }
        .flatten()
        .filter { it.isFile && VisitFileNameUtil.isVisitFileName(it) }
        .map {
          val noteId = VisitFileNameUtil.getNoteIdFromFile(it)
          VisitHistoryFile(it, noteId, outForVisitFile)
        }
        // Group by note id.
        .groupBy({ it.noteId })
        // Format the values into the data class.
        .mapValues { (noteId, files) ->
          VisitFilesForNote(noteId, files)
        }

    return visitFilesByNoteId
  }
}
