package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.data.IndexUpdateRequest
import com.thorg.core.index.data.ShallowParsedFileChangeEvents
import com.thorg.core.index.fileChangeProcessor.data.RemovedNotes
import com.thorg.core.index.fileChangeProcessor.data.StagedResult
import com.thorg.core.index.fileChangeProcessor.data.UpsertedNotes
import com.thorg.core.index.nameIndex.NameIndexUpdateResult
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.core.markdown.resolve.MarkdownResolutionProcessor
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent

/**
 * [FileChangeEventProcessorL0](thorg://notes/43l5sl8j7vs5ok8bidco6k2)
 *
 * Lower level FileChangeProcessor that is responsible for actual updates.
 *
 * Flows from [FileChangeEventProcessorL1]
 * */
@AnchorPoint("anchor_point.H2ZLd3TdlWDbYjarkAMQVNtA.E")
class FileChangeEventProcessorL0(
  private val outFactory: OutFactory,
  private val pathToNoteMap: PathToNoteMap,
  private val searchIndex: SearchIndex,
  private val noteNameIndex: NoteNameIndex,
  private val noteIdIndex: NoteIdIndex,
  private val markdownResolutionProcessor: MarkdownResolutionProcessor,
  private val fileChangeEventShallowParser: FileChangeEventShallowParser,
  private val descendantNotifierToReindex: DescendantNotifierToReindex,
) {
  val out = outFactory.getOutForClass(FileChangeEventProcessorL0::class)

  suspend fun processThatWeCareAbout(
    weCareAbout: StagedResult
  ): List<StagedEntryProcessedEvent> {
    val parsedPerChangeType = fileChangeEventShallowParser.shallowParse(weCareAbout)

    return process(
      parsedPerChangeType,
    )
  }

  suspend fun process(events: ShallowParsedFileChangeEvents): List<StagedEntryProcessedEvent> {
    logDebugAboutToProcess(events)

    return processInternal(events)
  }


  private suspend fun processInternal(events: ShallowParsedFileChangeEvents): List<StagedEntryProcessedEvent> {
    // Notify descendants for re-indexing BEFORE updating indexes
    // (needs access to previous state via pathToNoteMap to detect title changes)
    descendantNotifierToReindex.notifyDescendantsIfNeeded(events.notesThatExist)

    val removedNotes = updateFileToNoteMap(events)
    val nameIndexUpdateResult = updateNoteNameIndex(events)


    val indexUpdateRequest = events.toIndexUpdateRequest(removedNotes)

    noteIdIndex.update(
      indexUpdateRequest = indexUpdateRequest,
      stubChanges = nameIndexUpdateResult.stubChanges,
    )

    // We want the Markdown processor to happen after note name index update.
    // As Markdown processor has dependency on resolving note names.
    //
    // We place the Markdown processing ahead of search as Markdown processing
    // is more important for single document changes.
    updateMarkdownResolutionProcessor(
      UpsertedNotes(
        notes = events.notesThatExist,
      ),
      removedNotes,
    )

    searchIndex.updateIndexThreadSafe(indexUpdateRequest)

    logDebugJustProcessed(events)

    return events.toProcessedEvents()
  }

  private suspend fun logDebugJustProcessed(events: ShallowParsedFileChangeEvents) {
    if (events.shallowParseableNotes.isNotEmpty()) {
      out.debug(
        "exist_file_change_events_just_processed",
      ) {
        events.shallowParseableNotes.map { it.stagedEntry }.map { Val(it, ValType.EVENT) }
      }
    }

    if (events.deleted.isNotEmpty()) {
      out.debug(
        "deleted_file_change_events_just_processed",
      ) {
        events.deleted.map { it.stagedEntry }.map { Val(it, ValType.EVENT) }
      }
    }
  }

  private suspend fun logDebugAboutToProcess(events: ShallowParsedFileChangeEvents) {
    if (events.shallowParseableNotes.isNotEmpty()) {
      out.debug(
        "exist_file_change_events_about_to_be_processed",
      ) {
        events.shallowParseableNotes.map { it.stagedEntry }.map { Val(it, ValType.EVENT) }
      }
    }

    if (events.deleted.isNotEmpty()) {
      out.debug(
        "deleted_file_change_events_about_to_be_processed",
      ) {
        events.deleted.map { it.stagedEntry }.map { Val(it, ValType.EVENT) }
      }
    }
  }

  private suspend fun updateMarkdownResolutionProcessor(
    upsertedNotes: UpsertedNotes,
    removedNotes: RemovedNotes,
  ) {
    markdownResolutionProcessor.process(
      upsertedNotes = upsertedNotes,
      removedNotes = removedNotes,
    )
  }


  private suspend fun updateNoteNameIndex(events: ShallowParsedFileChangeEvents): NameIndexUpdateResult =
    noteNameIndex.updateIndexWithNotes(
      addedOrModifiedNotes = events.notesThatExist,
      deletedNotePaths = events.pathsOfDeletedNotes,
    )

  private suspend fun updateFileToNoteMap(events: ShallowParsedFileChangeEvents): RemovedNotes {
    val removedNotes =
      pathToNoteMap.removeNotesByFilePathsTyped(events.pathsOfDeletedNotes)

    pathToNoteMap.upsertNotes(events.notesThatExist)

    return RemovedNotes(
      notes = removedNotes,
    )
  }
}

private fun ShallowParsedFileChangeEvents.toIndexUpdateRequest(removedNotes: RemovedNotes): IndexUpdateRequest {
  return IndexUpdateRequest(
    this.notesThatExist,
    removedNotes.toNoteIds(),
  )
}
