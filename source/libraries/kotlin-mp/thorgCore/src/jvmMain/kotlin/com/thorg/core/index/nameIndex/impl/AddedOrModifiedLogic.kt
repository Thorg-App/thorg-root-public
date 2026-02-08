package com.thorg.core.index.nameIndex.impl

import com.thorg.core.data.core.Note
import com.thorg.core.data.extensions.containsByFilePath
import com.thorg.core.index.nameIndex.StubChanges

internal class AddedOrModifiedLogic(
  private val rawLogic: RawLogic,
  private val unexpectedSignaller: NoteNameIndexUnexpectedSignaller,
  private val additionLogic: AdditionLogic,
  private val updateLogic: UpdateLogic,
) {
  /**
   * We will figure out using data in this index whether something was added or modified.
   * This is done by checking the existence of the note in the indexes.
   * Main motivation of this is to account for race conditions due to FileCreate/FileModify
   * back emission described in:
   * [race-condition-on-file-create in FileChangeEventDeduplicatorImpl](thorg://notes/9jbt1qmbkzknxvz6jhny3rl)
   * */
  suspend fun processAddedOrModified(addedOrModified: List<Note>): StubChanges {
    val split = addedOrModified.splitIntoAddedAndModified()

    val addedStubs = additionLogic.addNewNotes(split.added)

    // We want the update to happen after creation.
    val deletedStubs = updateLogic.updateNotes(split.modified)

    return StubChanges(
      addedStubs,
      deletedStubs,
    )
  }

  /**
   * NOTE: this will deem transition from STUB->NOTE (if we add a real note in place of a stub
   * as modified and not newly added).
   * */
  private suspend fun List<Note>.splitIntoAddedAndModified(): AddedOrModifiedNotes {
    val added = mutableListOf<Note>()
    val modified = mutableListOf<Note>()

    forEach { note ->

      if (rawLogic.isInDirectIdx(note)) {
        // Note is in direct index, hence deeming it as a modification.
        modified.add(note)

        checkInChildIndexIfNotTopLevelOrSignalUnexpected(note)
      } else {
        // We did not find the note in direct index. Hence, deeming it as an addition.
        added.add(note)

        checkNotInChildIndexOrSignalUnexpected(note)
      }
    }

    return AddedOrModifiedNotes(added, modified)
  }

  private suspend fun checkInChildIndexIfNotTopLevelOrSignalUnexpected(note: Note) {
    val parent = note.parentNoteNameLowercase

    if (parent == null) {
      // Deeming as top level nothing else to do.
      return
    }

    val siblings = rawLogic.getFromChildIndex(parent)

    if (siblings == null || !siblings.containsByFilePath(note)) {
      unexpectedSignaller.signalUnexpectedCaseDuringAddModify(
        AddModifyUnexpectedCase.IN_DIRECT_INDEX_BUT_NOT_IN_CHILDREN_INDEX,
        note,
      )
    }
  }

  private suspend fun checkNotInChildIndexOrSignalUnexpected(note: Note) {
    val parent = note.parentNoteNameLowercase

    // Verify that the child index does not have this note, as this should be a new note
    // hence it should be in the child index.
    //
    // Micro [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v): conditionally
    // turn off these extra validation.
    val siblings = rawLogic.getFromChildIndex(parent)

    if (siblings != null && siblings.containsByFilePath(note)) {
      unexpectedSignaller.signalUnexpectedCaseDuringAddModify(
        AddModifyUnexpectedCase.NOT_IN_DIRECT_INDEX_BUT_IN_CHILDREN_INDEX,
        note,
      )
    }
  }
}

data class AddedOrModifiedNotes(
  val added: List<Note>,
  val modified: List<Note>,
)

enum class AddModifyUnexpectedCase {
  NOT_IN_DIRECT_INDEX_BUT_IN_CHILDREN_INDEX,
  IN_DIRECT_INDEX_BUT_NOT_IN_CHILDREN_INDEX,
}
