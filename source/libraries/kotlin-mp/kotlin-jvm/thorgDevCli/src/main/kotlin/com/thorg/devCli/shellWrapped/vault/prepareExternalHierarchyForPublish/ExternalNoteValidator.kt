package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.isRelationshipNote
import com.thorg.core.data.core.isTag
import com.thorg.core.kernel.ThorgKernel

/**
 * [ExternalNoteValidator] for [com.thorg.devCli.shellWrapped.vault.PrepareExternalHierarchyForPublishMain]
 *
 * Validates notes in destination workspace.
 *
 * Checks for:
 * - Broken links (unresolved outgoing links)
 * - Forbidden words (case-insensitive)
 * - Empty notes
 * - Stub notes
 *
 * @property exemptDocNoteIds Note IDs that are allowed to be missing from exported notes
 *   even if they appear in ThorgDocNoteId.kt/DocNoteId.ts
 * @property urlScanFileExtensions File extensions to scan for doc note URL references
 */
class ExternalNoteValidator(
  private val kernel: ThorgKernel,
  private val forbiddenWords: List<String>,
  private val exemptDocNoteIds: Set<String>,
  private val urlScanFileExtensions: List<String>,
  private val outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(ExternalNoteValidator::class)

  /**
   * Validates all notes in the workspace.
   *
   * Uses functional approach without mutable state accumulation.
   *
   * @return Validation report with all issues found
   */
  suspend fun validateAll(): ValidationReport {
    val notes = kernel.notes()

    out.info("starting_validation", Val(notes.size, ValType.COUNT))

    // Functional approach - no mutable state accumulation
    val noteIssues =
      notes.flatMap { note ->
        buildList {
          // Check for stub notes
          if (note.isStub) {
            add(ValidationIssue.stubNote(note))
          }

          // Validate links
          addAll(validateLinks(note))

          // Validate forbidden words
          addAll(validateForbiddenWords(note))

          // Validate empty content
          if (!note.isRelationshipNote() && !note.isTag() && isEmptyNote(note)) {
            add(ValidationIssue.emptyNote(note))
          }
        }
      }

    // Validate doc notes
    val docNoteIssues = validateDocNotes(notes)

    val allIssues = noteIssues + docNoteIssues

    out.info(
      "validation_complete",
      Val(notes.size, ValType.COUNT),
      Val(allIssues.size, ValType.COUNT),
    )

    return ValidationReport(
      totalNotesValidated = notes.size,
      issues = allIssues,
    )
  }

  /**
   * Validates outgoing links from a note.
   *
   * @return List of unresolved link issues
   */
  private suspend fun validateLinks(note: Note): List<ValidationIssue> =
    note
      .outgoingLinks()
      .unsortedLinks
      .filter { it.isUnresolved }
      .map { ValidationIssue.unresolvedLink(note, it) }

  /**
   * Validates note content for forbidden words.
   *
   * Note: Uses substring matching which may have false positives
   * (e.g., "TODO" matches "TODOIST", "#internal" matches "international").
   * This is acceptable for MVP as it catches common cases.
   * Future enhancement: Add word boundary matching for more precision.
   *
   * @return List of forbidden word issues
   */
  private fun validateForbiddenWords(note: Note): List<ValidationIssue> {
    val contentLower = note.markdownContentRaw().lowercase()

    return forbiddenWords
      .filter { word -> contentLower.contains(word.lowercase()) }
      .map { word -> ValidationIssue.forbiddenWord(note, word) }
  }

  /**
   * Checks if note content is empty or blank.
   *
   * @return true if note content contains only whitespace
   */
  private fun isEmptyNote(note: Note): Boolean = note.markdownContentRaw().isBlank()

  /**
   * Validates that all required doc notes are present in the workspace.
   *
   * Checks that all note IDs from ThorgDocNoteId.kt and DocNoteId.ts
   * exist in the exported notes, excluding exempt note IDs.
   *
   * @param notes All notes in the workspace
   * @return List of issues for missing doc notes
   */
  private fun validateDocNotes(notes: List<Note>): List<ValidationIssue> {
    val thorgRoot =
      System.getenv("THORG_ROOT")
        ?: return listOf(
          ValidationIssue(
            noteId = "<error>",
            noteName = "<error>",
            issueType = ValidationIssue.IssueType.MISSING_DOC_NOTE,
            details = "THORG_ROOT environment variable is not set",
          ),
        )

    val expectedDocNoteIds =
      try {
        DocNoteIdParser.parseAllDocNoteIds(thorgRoot, urlScanFileExtensions)
      } catch (e: DocNoteIdParserException) {
        return listOf(
          ValidationIssue(
            noteId = "<error>",
            noteName = "<error>",
            issueType = ValidationIssue.IssueType.MISSING_DOC_NOTE,
            details = "Failed to parse doc note ID files: ${e.message}",
          ),
        )
      }

    val existingNoteIds = notes.map { it.id.toString() }.toSet()

    return expectedDocNoteIds
      .filter { it !in existingNoteIds }
      .filter { it !in exemptDocNoteIds } // Exclude exempt note IDs
      .map { ValidationIssue.missingDocNote(it) }
  }
}
