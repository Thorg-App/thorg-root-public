package com.thorg.core.kernel.logic.noteCreation

/**
 * Request to check if a note name is eligible for creation.
 * Decoupled from search-specific types (SimpleSearchRequest).
 *
 * @param noteName The proposed note name (without .md extension).
 *   See [Note Name](thorg://notes/0j9jbeegeekkgh3facwp5tq)
 */
data class IsNoteEligibleForCreationRequest(
  val noteName: String,
)
