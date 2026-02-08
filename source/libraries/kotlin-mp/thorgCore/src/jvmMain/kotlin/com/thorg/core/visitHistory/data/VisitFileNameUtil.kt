package com.thorg.core.visitHistory.data

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.util.verify

/** [Visit History file Location](thorg://notes/cqgcad6pqaiwysbesyijq4n) */
object VisitFileNameUtil {
  private const val SUFFIX = ".note_visit_log"

  fun getFileNameForNoteId(noteId: String): String = "${noteId}$SUFFIX"

  fun getNoteIdFromFile(file: File): String {
    verify(file.name.endsWith(SUFFIX)) {
      MessageWithValues(
        "Visit file name does not end with '$SUFFIX'.",
        Val(
          file,
          ValType.FILE,
        ),
      )
    }

    return file.name.removeSuffix(SUFFIX)
  }

  fun isVisitFileName(file: File): Boolean =
    file.name.endsWith(SUFFIX)
}
