package com.thorg.core.kernel.logic.noteCreation

import com.fasterxml.jackson.annotation.JsonInclude
import kotlinx.serialization.Serializable

/**
 * API representation of note creation eligibility check result.
 *
 * Provides structured feedback about whether a note can be created
 * and why not (if not eligible).
 */
@Serializable
@JsonInclude(JsonInclude.Include.ALWAYS) // Override global NON_NULL default so empty-string fields are always serialized
data class NoteCreationEligibilityApiReply(
  val isEligibleForNewNote: Boolean,
  /**
   * The name that would be used for note creation.
   *
   * Derived from the search query via [com.thorg.core.noteName.NoteNameUtil.searchStringToNoteName]
   * (e.g., spaces become dashes). Designed for post-processing scenarios such as
   * future prefix search (e.g., "^some-string" -> "some-string").
   */
  val noteNameForCreation: String,
  /** Human-readable reason why the note cannot be created. Null when eligible. */
  val reasonWhyNotEligible: String? = null,
  /**
   * Structured reason for ineligibility. Null when eligible.
   * Enables client-side logic without parsing [reasonWhyNotEligible] string.
   */
  val reason: NoteCreationEligibilityReason? = null,
  /**
   * Existing notes when [reason] is [NoteCreationEligibilityReason.NOTE_ALREADY_EXISTS].
   * Empty list otherwise. Contains minimal note info for navigation purposes.
   */
  val existingNotes: List<ExistingNoteForNavigation> = emptyList(),
) {

  companion object {
    /** Human-readable message for NoteAlreadyExists. */
    const val MSG_NOTE_ALREADY_EXISTS = "A note named \"%s\" already exists"

    /** Human-readable message for NoteAlreadyExistsInVault. */
    const val MSG_NOTE_ALREADY_EXISTS_IN_VAULT = "A note named \"%s\" already exists in vault \"%s\""

    /** Human-readable message for InvalidFileName. */
    const val MSG_INVALID_FILE_NAME = "\"%s\" is not a valid file name: %s"

    /**
     * Converts internal [NoteCreationEligibilityResult] to API representation.
     *
     * @param result The internal eligibility result from the business logic
     * @param noteName The name for which eligibility was checked
     * @return API representation with human-readable reason if not eligible
     */
    fun from(result: NoteCreationEligibilityResult, noteName: String): NoteCreationEligibilityApiReply =
      when (result) {
        is NoteCreationEligibilityResult.Eligible ->
          NoteCreationEligibilityApiReply(
            isEligibleForNewNote = true,
            noteNameForCreation = noteName,
            reasonWhyNotEligible = null,
            reason = null,
            existingNotes = emptyList(),
          )

        is NoteCreationEligibilityResult.NoteAlreadyExists ->
          NoteCreationEligibilityApiReply(
            isEligibleForNewNote = false,
            noteNameForCreation = noteName,
            reasonWhyNotEligible = MSG_NOTE_ALREADY_EXISTS.format(result.noteName),
            reason = NoteCreationEligibilityReason.NOTE_ALREADY_EXISTS,
            existingNotes = result.existingNotes.map { ExistingNoteForNavigation.from(it) },
          )

        is NoteCreationEligibilityResult.NoteAlreadyExistsInVault ->
          NoteCreationEligibilityApiReply(
            isEligibleForNewNote = false,
            noteNameForCreation = noteName,
            reasonWhyNotEligible = MSG_NOTE_ALREADY_EXISTS_IN_VAULT.format(result.noteName, result.vaultName),
            reason = NoteCreationEligibilityReason.NOTE_ALREADY_EXISTS,
            existingNotes = emptyList(), // Vault-specific flow, caller knows which vault
          )

        is NoteCreationEligibilityResult.InvalidFileName ->
          NoteCreationEligibilityApiReply(
            isEligibleForNewNote = false,
            noteNameForCreation = noteName,
            reasonWhyNotEligible = MSG_INVALID_FILE_NAME.format(result.noteName, result.reason),
            reason = NoteCreationEligibilityReason.INVALID_FILE_NAME,
            existingNotes = emptyList(),
          )
      }
  }
}
