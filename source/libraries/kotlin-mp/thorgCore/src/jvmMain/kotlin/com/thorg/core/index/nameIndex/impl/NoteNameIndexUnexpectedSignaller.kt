package com.thorg.core.index.nameIndex.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.FilePath
import com.asgard.core.out.LogLevel
import com.asgard.core.out.Out
import com.thorg.core.data.core.Note

class NoteNameIndexUnexpectedSignaller(
  private val out: Out,
) {
  suspend fun signalUnexpectedCaseDuringDeletion(
    unexpectedCaseType: DeletionUnexpectedCase,
    notePath: FilePath,
  ) {
    signalUnexpectedDuringDeletion(
      unexpectedCaseType,
      listOf(
        Val(notePath, ValType.FILE_PATH_TYPED),
      ),
    )
    // TODO: Consider signalling to the user that index reload is likely needed.
  }

  suspend fun signalUnexpectedDuringDeletion(
    unexpectedCaseType: DeletionUnexpectedCase,
    values: List<Val>,
  ) {
    out.log(
      LogLevel.WARN,
      "DeletionUnexpectedCase=[$unexpectedCaseType] encountered during deletion of note.",
    ) {
      values
    }
  }

  suspend fun signalUnexpectedCaseDuringAddModify(
    unexpectedCase: AddModifyUnexpectedCase,
    note: Note,
  ) {
    out.warn(
      "AddModifyUnexpectedCase=[$unexpectedCase] encountered during addition/modify of note.",
      Val(note.noteNameOriginalCase, ValType.NOTE_NAME),
      // TODO: add more info (like file path to note to disambiguate notes in different vaults.)
    )
  }
}
