package com.thorg.core.index.fileChangeProcessor

import com.thorg.core.index.data.ShallowParsedFileChangeEvents
import com.thorg.core.index.data.ShallowParsedNonMarkdownNotification
import com.thorg.core.index.data.ShallowParsedNonParseableNotification
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry
import com.thorg.core.index.fileChangeProcessor.data.StagedResult
import com.thorg.core.index.fileChangeProcessor.data.notification.ShallowParsedFileAbsentNotification
import com.thorg.core.index.fileChangeProcessor.data.notification.ShallowParsedFileAbsentNotification.AbsenceFoundFrom
import com.thorg.core.index.fileChangeProcessor.data.notification.ShallowParsedNoteExistsEvent
import com.thorg.core.markdown.shallowParse.NoteShallowParserL3VaultAware
import com.thorg.core.markdown.shallowParse.data.ShallowParseStatusType
import com.thorg.core.markdown.shallowParse.data.ShallowParseStatusType.COULD_NOT_PARSE
import com.thorg.core.markdown.shallowParse.data.ShallowParseStatusType.MISSING_FILE
import com.thorg.core.markdown.shallowParse.data.ShallowParseStatusType.NOT_MARKDOWN_FILE
import com.thorg.core.markdown.shallowParse.data.ShallowParseStatusType.SUCCESS_SHALLOW_PARSE
import com.thorg.core.markdown.shallowParse.data.ShallowParsedResult

class FileChangeEventShallowParser(
  private val noteShallowParserL3VaultAware: NoteShallowParserL3VaultAware,
) {
  suspend fun shallowParse(result: StagedResult): ShallowParsedFileChangeEvents {
    // Pass StagedEntry directly - event extraction happens at notification creation
    val shallowParsed: List<ShallowParsedResult<StagedEntry>> =
      noteShallowParserL3VaultAware.shallowParseForEntriesUnordered(result.toIndex)

    val shallowParsedFileChangeEvents =
      ShallowParsedFileChangeEvents(
        shallowParseableNotes = filterToSuccess(shallowParsed),
        nonMarkdown = filterToNonMarkdown(shallowParsed),
        nonParseable = filterToCouldNotParse(shallowParsed),
        deleted = filterToDeleted(shallowParsed, result.toDeindex),
      )

    check(result.size == shallowParsedFileChangeEvents.size) {
      "Shallow parsed result size (${shallowParsedFileChangeEvents.size}) " +
        "does not match input size (${result.size})"
    }

    return shallowParsedFileChangeEvents
  }

  private fun filterToDeleted(
    shallowParsed: List<ShallowParsedResult<StagedEntry>>,
    toDeindex: List<StagedEntry>,
  ): List<ShallowParsedFileAbsentNotification> = toDeindex.toAbsentNotifications() +
    shallowParsed
      .filterByStatusType(MISSING_FILE)
      .map { it.toAbsentNotification() }

  private fun filterToCouldNotParse(shallowParsed: List<ShallowParsedResult<StagedEntry>>): List<ShallowParsedNonParseableNotification> =
    shallowParsed
      .filterByStatusType(COULD_NOT_PARSE)
      .map { it.toNonParseableNotification() }

  private fun filterToNonMarkdown(shallowParsed: List<ShallowParsedResult<StagedEntry>>): List<ShallowParsedNonMarkdownNotification> =
    shallowParsed
      .filterByStatusType(NOT_MARKDOWN_FILE)
      .map { it.toNonMarkdownNotification() }

  private fun filterToSuccess(shallowParsed: List<ShallowParsedResult<StagedEntry>>): List<ShallowParsedNoteExistsEvent> =
    shallowParsed
      .filterByStatusType(SUCCESS_SHALLOW_PARSE)
      .map { it.toShallowParsedNoteExistsEvent() }
}

/** Pass StagedEntry directly to notification. */
private fun ShallowParsedResult<StagedEntry>.toNonParseableNotification(): ShallowParsedNonParseableNotification =
  ShallowParsedNonParseableNotification(
    stagedEntry = this.metadata,
  )

/** Pass StagedEntry directly to notification. */
private fun ShallowParsedResult<StagedEntry>.toNonMarkdownNotification(): ShallowParsedNonMarkdownNotification =
  ShallowParsedNonMarkdownNotification(
    stagedEntry = this.metadata,
  )

private fun List<ShallowParsedResult<StagedEntry>>.filterByStatusType(
  statusType: ShallowParseStatusType,
): List<ShallowParsedResult<StagedEntry>> = this.filter { it.status.type == statusType }

/** Pass StagedEntry directly to notification. */
private fun ShallowParsedResult<StagedEntry>.toAbsentNotification(): ShallowParsedFileAbsentNotification =
  ShallowParsedFileAbsentNotification(
    stagedEntry = this.metadata,
    filePath = this.metadata.filePath,
    absenceFoundFrom = AbsenceFoundFrom.FROM_PARSING,
  )

/** Pass StagedEntry directly to notification. */
private fun ShallowParsedResult<StagedEntry>.toShallowParsedNoteExistsEvent(): ShallowParsedNoteExistsEvent =
  ShallowParsedNoteExistsEvent(
    stagedEntry = this.getNoteAndMetadata().metadata,
    note = this.getNoteAndMetadata().note,
  )

private fun List<StagedEntry>.toAbsentNotifications(): List<ShallowParsedFileAbsentNotification> =
  map {
    ShallowParsedFileAbsentNotification(
      stagedEntry = it,
      filePath = it.filePath,
      absenceFoundFrom = AbsenceFoundFrom.FROM_EVENT,
    )
  }
