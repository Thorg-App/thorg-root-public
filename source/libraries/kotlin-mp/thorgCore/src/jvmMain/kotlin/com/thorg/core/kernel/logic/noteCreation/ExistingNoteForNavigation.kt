package com.thorg.core.kernel.logic.noteCreation

import com.thorg.core.data.core.Note
import kotlinx.serialization.Serializable

/**
 * Minimal note information for navigation to existing notes.
 *
 * Used in [NoteCreationEligibilityApiReply] to provide navigation data
 * when note creation is blocked because the note already exists.
 * Contains only the fields needed to construct a file path for navigation.
 */
@Serializable
data class ExistingNoteForNavigation(
  /** Note ID */
  val id: String,
  /** Note name (file name without extension) */
  val name: String,
  /** Absolute path to the vault */
  val vaultPath: String,
  /** Title from front-matter (for display purposes) */
  val title: String?,
) {
  companion object {
    /**
     * Creates an [ExistingNoteForNavigation] from a [Note].
     */
    fun from(note: Note): ExistingNoteForNavigation =
      ExistingNoteForNavigation(
        id = note.id,
        name = note.noteNameOriginalCase,
        vaultPath = note.vault.directory.path.absoluteNormalizedPathStr,
        title = note.title,
      )
  }
}
