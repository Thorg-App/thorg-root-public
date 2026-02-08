package com.thorg.core.index.data

import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Note
import com.thorg.core.index.fileChangeProcessor.data.notification.ShallowParsedFileAbsentNotification
import com.thorg.core.index.fileChangeProcessor.data.notification.ShallowParsedNoteExistsEvent
import com.thorg.core.markdown.shallowParse.data.ShallowParseStatusType
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.orchestration.events.data.ProcessingType
import kotlin.collections.mutableMapOf

data class ShallowParsedFileChangeEvents(
  val shallowParseableNotes: List<ShallowParsedNoteExistsEvent>,
  val nonMarkdown: List<ShallowParsedNonMarkdownNotification>,
  val nonParseable: List<ShallowParsedNonParseableNotification>,
  val deleted: List<ShallowParsedFileAbsentNotification>,
) {

  /**
   * NOTE: even if this method is not used yet. Let's make sure we have this here
   *       as it works as compilation tie in if we add a new ShallowParseStatusType
   *       this exhaustive when statement will break at compile time showing us
   *       that this class needs to be updated.*/
  fun getForStatusType(statusType: ShallowParseStatusType) {
    when (statusType) {
      ShallowParseStatusType.SUCCESS_SHALLOW_PARSE -> shallowParseableNotes
      ShallowParseStatusType.NOT_MARKDOWN_FILE -> nonMarkdown
      ShallowParseStatusType.COULD_NOT_PARSE -> nonParseable
      ShallowParseStatusType.MISSING_FILE -> deleted
    }
  }

  val size: Int by lazy {
    shallowParseableNotes.size +
      nonMarkdown.size +
      nonParseable.size +
      deleted.size
  }

  val notesThatExist: List<Note> by lazy {
    shallowParseableNotes.map { it.note }
  }
  val pathsOfDeletedNotes: List<FilePath> by lazy {
    deleted.map { it.filePath }
  }

  fun toProcessedEvents(): List<StagedEntryProcessedEvent> {
    val existProcessed =
      shallowParseableNotes.map {
        StagedEntryProcessedEvent(
          processed = it.stagedEntry,
          note = it.note,
          processingType = ProcessingType.PROCESSED,
        )
      }

    val deletedProcessed =
      deleted.map {
        StagedEntryProcessedEvent(
          processed = it.stagedEntry,
          processingType = ProcessingType.PROCESSED,
        )
      }

    val nonMarkdownProcessed =
      nonMarkdown.map {
        StagedEntryProcessedEvent(
          processed = it.stagedEntry,
          processingType = ProcessingType.NO_OP_DEEMED_NOT_MARKDOWN,
        )
      }

    val nonParseableProcessed =
      nonParseable.map {
        StagedEntryProcessedEvent(
          processed = it.stagedEntry,
          processingType = ProcessingType.NO_OP_COULD_NOT_SHALLOW_PARSE,
        )
      }

    return existProcessed + deletedProcessed + nonMarkdownProcessed + nonParseableProcessed
  }

}
