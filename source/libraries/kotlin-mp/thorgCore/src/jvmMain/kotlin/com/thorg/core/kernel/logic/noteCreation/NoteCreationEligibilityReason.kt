package com.thorg.core.kernel.logic.noteCreation

import kotlinx.serialization.Serializable

/**
 * Structured reason for why a note cannot be created.
 * Used in API responses to enable client-side logic without string parsing.
 */
@Serializable
enum class NoteCreationEligibilityReason {
  /** Note with the same name already exists (in one or more vaults). */
  NOTE_ALREADY_EXISTS,

  /** The note name contains invalid characters for file systems. */
  INVALID_FILE_NAME,
}
