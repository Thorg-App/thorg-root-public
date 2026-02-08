package com.thorg.core.index.nameIndex.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.FilePath
import com.asgard.core.out.LogLevel
import com.asgard.core.out.Out
import com.thorg.core.data.core.Note
import com.thorg.core.data.extensions.doesFilePathMatch

// TODO: Refactor unexpected cases into unexpected signaller.
//
// TODO: Circle back to add unit tests for auto recovery upon unexpected cases.
internal class Logger(
  private val out: Out,
) {
  suspend fun logErrorWhenNotFoundInDirectIndexDuringUpdate(note: Note) {
    out.error(
      "updateNote: Did not find a note in the direct index that matches name. " +
        "This is unexpected as this is a note update and this note should have " +
        "been in the index already.",
      mapOf(
        LogLevel.ERROR to {
          listOf(
            Val(note.noteNameOriginalCase, ValType.NOTE_NAME_ORIGINAL_CASE),
          )
        },
      ),
    )
  }

  suspend fun logErrorWhenNotFoundInChildrenIndexDuringUpdate(
    note: Note,
    parentLowercase: String,
  ) {
    out.error(
      "updateChildrenIndexIfNotTopLevel: Did not find a childrenList when looking for " +
        "children list of parent of this note. Since note has a parent. " +
        "We would have expected to find a list of children for the parent note. " +
        "Hence unexpected state. We will update the child list for the parent note. " +
        "But this is not expected.",
      Val(note.noteNameOriginalCase, ValType.NOTE_NAME_ORIGINAL_CASE, "note_in_question"),
      Val(parentLowercase, ValType.NOTE_NAME_LOWERCASE, name = "not_found_parent_note_in_children_index"),
    )
  }

  suspend fun logErrorIfCannotFindFilePathDuringUpdate(
    list: List<Note>,
    note: Note,
    typeOfList: String,
  ) {
    if (list.find { it.doesFilePathMatch(note) } == null) {
      out.error(
        "updateNote: Did not find a note in the [$typeOfList] list that matches file path. " +
          "This is unexpected as this is a note update and this note should have " +
          "been in the index already.",
        Val(note.fullFilePathStr, ValType.FILE_PATH_STRING),
        Val(note.id, ValType.NOTE_ID),
      )
    }
  }

  suspend fun logDebugUpdateNoteNameIndexCalled(
    addedOrModified: List<Note>,
    deletedNotePaths: List<FilePath>,
  ) {
    out.info("updateNoteNameIndexInternal") {
      listOf(
        Val(addedOrModified.size, ValType.SIZE, "added_or_modified_notes"),
        Val(deletedNotePaths.size, ValType.SIZE, "deleted_note_paths"),
      )
    }
//    out.debug("updateNoteNameIndexInternal") {
//      listOf(
//        Val(addedOrModified.names(), ValType.LIST_OF_NOTE_NAMES, "added_or_modified_notes"),
//        Val(deletedNotePaths, ValType.FILE_PATHS_AS_STRING_LIST, "deleted_note_paths"),
//      )
//    }
  }
}
