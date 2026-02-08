package com.thorg.server.controller.thorg.supporter.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.controller.thorg.supporter.NoteFinder
import com.thorg.server.exception.PathNotFoundException
import com.thorg.server.exception.PathNotInWorkspaceException
import jakarta.inject.Singleton

@Singleton
class NoteFinderImpl(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) : NoteFinder {
  private val out: Out = outFactory.getOutForClass(NoteFinderImpl::class)

  override suspend fun findNoteByPathInWorkspaceOrNull(notePath: String): Note? {
    out.info(
      "Looking up note by path",
      Val(notePath, ValType.FILE_PATH_STRING),
    )

    // 1. Check if the path exists.
    val noteFile = file(notePath)
    if (!noteFile.exists()) {
      throw PathNotFoundException(
        "Note path does not exist at all.",
        Val(notePath, ValType.FILE_PATH_STRING),
      )
    }

    // 2. Check if the path is within the workspace
    val workspaceDir = thorgKernel.workspace().directoryWorkspace.absoluteNormalizedPathStr
    if (!notePath.startsWith(workspaceDir)) {
      throw PathNotInWorkspaceException(
        "Note path is not within the workspace of this thorg server",
        Val(notePath, ValType.FILE_PATH_STRING),
        Val(workspaceDir, ValType.FILE_PATH_STRING),
      )
    }

    val note = thorgKernel.workspace().getNoteByPath(filePath(notePath))
    return note
  }

  override suspend fun findNoteByPathOrNull(notePath: String): Note? {
    val note = thorgKernel.workspace().getNoteByPath(filePath(notePath))

    return note
  }
}
