package com.thorg.core.kernel.logic.noteCreation

import com.asgard.core.file.FileNameValidation
import com.asgard.core.file.FileNameValidationResult
import com.thorg.core.data.core.Vault
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityResult.Eligible
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityResult.InvalidFileName
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityResult.NoteAlreadyExists
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityResult.NoteAlreadyExistsInVault

/**
 * Single source of truth for note creation eligibility checks.
 *
 * Checks:
 * 1. No existing notes with the same name (case-insensitive)
 * 2. Name is valid for cross-platform file systems
 *
 * This class is stateless and safe for concurrent use.
 */
class IsNoteEligibleForCreationLogic(
  private val noteNameIndex: NoteNameIndex,
) {
  /**
   * Checks whether the given note name is eligible for creation.
   *
   * @param request The request containing the proposed note name
   * @return [Eligible] if note can be created, or a specific failure reason
   */
  suspend fun checkEligibility(request: IsNoteEligibleForCreationRequest): NoteCreationEligibilityResult {
    val noteName = request.noteName

    // Check 1: Is the name valid for file systems?
    checkFileNameValidity(noteName)?.let { return it }

    // Check 2: Does a note with this name already exist? (case-insensitive)
    val existingNotes = noteNameIndex.notesForName(noteName.lowercase())
    if (existingNotes.isNotEmpty()) {
      return NoteAlreadyExists(noteName = noteName, existingNotes = existingNotes)
    }

    return Eligible
  }

  /**
   * Checks only the file name validity (cross-platform file system rules).
   *
   * @param noteName The proposed note name
   * @return [InvalidFileName] if invalid, null if valid
   */
  fun checkFileNameValidity(noteName: String): InvalidFileName? {
    val validationResult = FileNameValidation.validateFileName(noteName)
    if (validationResult is FileNameValidationResult.Valid) {
      return null
    }
    return InvalidFileName(
      noteName = noteName,
      reason = toUserFriendlyReason(validationResult),
    )
  }

  private fun toUserFriendlyReason(result: FileNameValidationResult): String =
    when (result) {
      is FileNameValidationResult.Valid -> error("Valid result should not be converted to reason")
      is FileNameValidationResult.NameIsBlank -> "Name cannot be blank"
      is FileNameValidationResult.ContainsForbiddenCharacters ->
        "Contains forbidden characters: ${result.formatForDisplay()}"
      is FileNameValidationResult.ContainsControlCharacters -> "Contains control characters"
      is FileNameValidationResult.EndsWithForbiddenSuffix ->
        when (result.suffix) {
          '.' -> "Name cannot end with a period"
          ' ' -> "Name cannot end with a space"
          else -> "Name cannot end with [${result.suffix}]"
        }
    }

  /**
   * Checks eligibility for creating a note in a specific vault.
   *
   * Unlike [checkEligibility] which checks ALL vaults (for search UI suggestions),
   * this method only blocks creation if a note with the same name exists in the
   * TARGET vault. Notes with the same name in different vaults are allowed.
   *
   * @param noteName The proposed note name
   * @param vault The target vault for creation
   * @return [Eligible] if note can be created, or a specific failure reason
   */
  suspend fun checkEligibilityForVault(noteName: String, vault: Vault): NoteCreationEligibilityResult {
    // Check 1: Is the name valid for file systems?
    checkFileNameValidity(noteName)?.let { return it }

    // Check 2: Does a note with this name exist in the TARGET vault?
    val existingNotes = noteNameIndex.notesForName(noteName.lowercase())
    val noteExistsInTargetVault = existingNotes.any { it.vault.directory.path == vault.directory.path }
    if (noteExistsInTargetVault) {
      return NoteAlreadyExistsInVault(noteName = noteName, vaultName = vault.name)
    }

    return Eligible
  }

  /**
   * Convenience method returning boolean for backward compatibility.
   *
   * @param request The request containing the proposed note name
   * @return true if note can be created, false otherwise
   */
  suspend fun isEligible(request: IsNoteEligibleForCreationRequest): Boolean =
    checkEligibility(request) is Eligible
}
