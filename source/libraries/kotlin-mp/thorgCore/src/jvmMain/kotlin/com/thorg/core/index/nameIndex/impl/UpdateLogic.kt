package com.thorg.core.index.nameIndex.impl

import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.DeletedStub

/** Class to group up methods that are specific to update of existing notes. */
internal class UpdateLogic(
  private val rawLogic: RawLogic,
  private val logger: Logger,
) {
  /** Update existing notes.
   *
   *  Expected to be called after addition of new notes has been processed.
   *  So that any new notes are added and any new stubs are created by the time
   *  this update is called. */
  suspend fun updateNotes(updatedNotes: List<Note>): List<DeletedStub> =
    updatedNotes
      .map {
        updateNote(it)
      }.flatten()

  /**
   * Notes were updated.
   *
   * We need to update the direct index.
   * We need to update any children index if there are any.*/
  private suspend fun updateNote(note: Note): List<DeletedStub> {
    val deletedStubs = mutableListOf<DeletedStub>()
    val maybeStubs = rawLogic.getFromDirectIndex(note.noteNameLowercase)
    if (maybeStubs != null && maybeStubs.size == 1 && maybeStubs[0].isStub) {
      deletedStubs.add(DeletedStub(maybeStubs[0]))
    }

    updateChildrenIndexIfNotTopLevel(note)

    updateDirectIndex(note)

    return deletedStubs
  }

  private suspend fun updateChildrenIndexIfNotTopLevel(note: Note) {
    // IF it's a top level note THEN we don't need to update the children index.
    val parentLowercase = note.parentNoteNameLowercase
    if (parentLowercase != null) {
      // It has a parent, we need to check the child index.
      var childrenList = rawLogic.getFromChildIndex(parentLowercase)

      if (childrenList == null) {
        logger.logErrorWhenNotFoundInChildrenIndexDuringUpdate(note, parentLowercase)

        childrenList = mutableListOf()
        rawLogic.putIntoChildIdx(parentLowercase, childrenList)
      }
      rawLogic.replaceInList(childrenList, note, "childrenIdx")
    }
  }

  private suspend fun updateDirectIndex(note: Note) {
    val noteNameLowercase = note.noteNameLowercase
    var list = rawLogic.getFromDirectIndex(noteNameLowercase)

    if (list == null) {
      logger.logErrorWhenNotFoundInDirectIndexDuringUpdate(note)

      list = mutableListOf()
      rawLogic.putIntoDirectIdx(noteNameLowercase, list)
    }

    rawLogic.replaceInList(list, note, "directIdx")
  }
}
