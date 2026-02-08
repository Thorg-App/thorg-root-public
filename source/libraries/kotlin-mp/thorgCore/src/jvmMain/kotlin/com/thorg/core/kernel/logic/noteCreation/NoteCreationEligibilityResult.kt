package com.thorg.core.kernel.logic.noteCreation

import com.thorg.core.data.core.Note

/**
 * Result of note creation eligibility check.
 * Uses sealed class for compile-time exhaustiveness checking.
 */
sealed class NoteCreationEligibilityResult {

  /** Note name is eligible for creation. */
  data object Eligible : NoteCreationEligibilityResult()

  /**
   * Note with same name already exists (in any vault).
   *
   * @param noteName The name of the note that was requested
   * @param existingNotes The list of existing notes with the same name (for navigation)
   */
  data class NoteAlreadyExists(
    val noteName: String,
    val existingNotes: List<Note>,
  ) : NoteCreationEligibilityResult()

  /** Note with same name already exists in the specified vault. */
  data class NoteAlreadyExistsInVault(val noteName: String, val vaultName: String) : NoteCreationEligibilityResult()

  /** Note name contains characters invalid for file names. */
  data class InvalidFileName(val noteName: String, val reason: String) : NoteCreationEligibilityResult()
}
