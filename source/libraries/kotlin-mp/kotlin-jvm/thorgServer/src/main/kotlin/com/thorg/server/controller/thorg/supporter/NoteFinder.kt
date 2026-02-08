package com.thorg.server.controller.thorg.supporter

import com.thorg.core.data.core.Note

/** Supporter for finding notes */
interface NoteFinder {
  /** Expects a path in workspace, if the path is not in workspace throws,
   *
   *  If the path is in workspace, file exists and not a note then null*/
  suspend fun findNoteByPathInWorkspaceOrNull(notePath: String): Note?

  /**
   *  Just simple checks [PathToNoteMap](thorg://notes/9qtck3s5xuqortqcqb6z7v9) and
   *  if its there returns note, if NOT then null.
   *
   *  The path does not have to exist or be in workspace. */
  suspend fun findNoteByPathOrNull(notePath: String): Note?
}
