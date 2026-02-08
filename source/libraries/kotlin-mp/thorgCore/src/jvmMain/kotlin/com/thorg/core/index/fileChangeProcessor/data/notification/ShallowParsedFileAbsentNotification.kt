package com.thorg.core.index.fileChangeProcessor.data.notification

import com.asgard.core.file.FilePath
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry

data class ShallowParsedFileAbsentNotification(
  val stagedEntry: StagedEntry,
  val filePath: FilePath,
  val absenceFoundFrom: AbsenceFoundFrom,
) {
  enum class AbsenceFoundFrom {
    /**
     * Typical scenario when we receive deletion event, and we process it as such. */
    FROM_EVENT,

    /** [Edge-Case: file-change-event-received-but-file-deleted-by-the-time-we-parse](thorg://notes/80acj1at1t8q3tgtm4zbg7g) */
    FROM_PARSING,
  }
}
