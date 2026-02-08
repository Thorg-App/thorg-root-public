package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter

/**
 * Detects title changes and queues descendants for re-indexing.
 *
 * When a note's title changes, all its descendants need to be re-indexed
 * because their TITLE_WITH_ANCESTORS field includes ancestor titles.
 *
 * Must be called BEFORE index updates to access previous note state
 * from PathToNoteMap.
 */
@AnchorPoint("anchor_point.DescendantNotifierToReindex.E")
class DescendantNotifierToReindex(
  private val pathToNoteMap: PathToNoteMap,
  private val noteNameIndex: NoteNameIndex,
  private val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
  private val outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(DescendantNotifierToReindex::class)

  /**
   * Check added/modified notes for title changes and queue descendants.
   *
   * @param addedOrModifiedNotes The NEW note data (not yet in indexes)
   */
  suspend fun notifyDescendantsIfNeeded(addedOrModifiedNotes: List<Note>) {
    for (note in addedOrModifiedNotes) {
      val previousNote = pathToNoteMap.getNoteForFileIfExists(note.filePath)
      val shouldReindex = shouldReindexDescendants(note, previousNote)

      if (shouldReindex) {
        queueDescendantsForReindex(note)
      }
    }
  }

  private suspend fun shouldReindexDescendants(
    newNote: Note,
    previousNote: Note?,
  ): Boolean = when {
    // Note existed and title changed
    previousNote != null -> previousNote.title != newNote.title

    // New note created - check if stub existed at this name
    else -> {
      val existingNotes = noteNameIndex.notesForName(newNote.noteNameLowercase)
      existingNotes.any { it.isStub }
    }
  }

  private suspend fun queueDescendantsForReindex(note: Note) {
    val descendants = noteNameIndex.descendantsOf(note)
    val realDescendants = descendants.filterNot { it.isStub }

    if (realDescendants.isNotEmpty()) {
      out.debug("queuing_descendants_for_reindex") {
        listOf(
          Val(note.noteNameLowercase, ValType.NOTE_NAME, "parent"),
          Val(realDescendants.size, ValType.COUNT, "descendant_count"),
        )
      }

      // #todo: let's have a more focused method name here rather than file modified maybe we
      //  just rename the entire method to be emit re-index request.
      manualFileChangesEventEmitter.emitFilesModified(
        realDescendants.map { it.filePath }
      )
    }
  }
}
