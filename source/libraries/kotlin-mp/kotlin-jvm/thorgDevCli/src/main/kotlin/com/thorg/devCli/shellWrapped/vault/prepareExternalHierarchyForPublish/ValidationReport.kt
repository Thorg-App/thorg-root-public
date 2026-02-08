package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.thorg.core.data.core.Note
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * [ValidationReport] for [com.thorg.devCli.shellWrapped.vault.PrepareExternalHierarchyForPublishMain]
 *
 * Validation report for external hierarchy publishing.
 *
 * Contains all validation issues found during the publish preparation process.
 */
@Serializable
data class ValidationReport(
  val totalNotesValidated: Int,
  val issues: List<ValidationIssue>,
) {
  /** Computed property: true if there are any validation issues */
  val hasErrors: Boolean
    get() = issues.isNotEmpty()

  /**
   * Serializes report to JSON string.
   *
   * Includes defensive error handling for serialization failures.
   */
  fun toJson(): String =
    try {
      Json {
        prettyPrint = true
      }.encodeToString(this)
    } catch (e: Exception) {
      // Fallback on serialization failure
      """{"error": "Failed to serialize validation report", "message": "${e.message}"}"""
    }

  companion object {
    /**
     * Creates an empty validation report (used for fatal errors).
     */
    fun empty() = ValidationReport(totalNotesValidated = 0, issues = emptyList())
  }
}

/**
 * Individual validation issue for a note.
 */
@Serializable
data class ValidationIssue(
  val noteId: String,
  val noteName: String,
  val issueType: IssueType,
  val details: String,
) {
  @Serializable
  enum class IssueType {
    /** Note contains an unresolved outgoing link */
    UNRESOLVED_LINK,

    /** Note contains forbidden words */
    FORBIDDEN_WORD,

    /** Note content is empty or blank */
    EMPTY_NOTE,

    /** Stub note found in external hierarchy */
    STUB_NOTE,

    /** Required documentation note is missing from exported notes */
    MISSING_DOC_NOTE,
  }

  companion object {
    fun unresolvedLink(
      note: Note,
      link: EvaluatedNoteLink,
    ) = ValidationIssue(
      noteId = note.id.toString(),
      noteName = getNoteName(note),
      issueType = IssueType.UNRESOLVED_LINK,
      details = "Unresolved link to: ${link.parsedLink.pointsToAnchorlessLowercase}",
    )

    fun forbiddenWord(
      note: Note,
      word: String,
    ) = ValidationIssue(
      noteId = note.id.toString(),
      noteName = getNoteName(note),
      issueType = IssueType.FORBIDDEN_WORD,
      details = "Contains forbidden word: '$word'",
    )

    fun emptyNote(note: Note) =
      ValidationIssue(
        noteId = note.id.toString(),
        noteName = getNoteName(note),
        issueType = IssueType.EMPTY_NOTE,
        details = "Note content is empty or blank",
      )

    fun stubNote(note: Note) =
      ValidationIssue(
        noteId = note.id.toString(),
        noteName = getNoteName(note),
        issueType = IssueType.STUB_NOTE,
        details = "Stub note in external hierarchy",
      )

    fun missingDocNote(noteId: String) =
      ValidationIssue(
        noteId = noteId,
        noteName = "<missing>",
        issueType = IssueType.MISSING_DOC_NOTE,
        details = "Required documentation note with ID '$noteId' is missing from exported notes",
      )

    private fun getNoteName(note: Note): String = note.noteNameOriginalCase
  }
}
