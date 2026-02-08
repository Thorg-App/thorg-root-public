package com.thorg.core.sandboxThorg.impl

import com.asgard.core.file.impl.filePath
import com.asgard.core.util.env
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.sandboxThorg.TypeOfWorkspaceDirForDemo

suspend fun getWorkspaceDir(
  typeOfWorkspaceDir: TypeOfWorkspaceDirForDemo = TypeOfWorkspaceDirForDemo.MarkdownFilesForTests,
): DirectoryWorkspace {
  when (typeOfWorkspaceDir) {
    TypeOfWorkspaceDirForDemo.YourOwnWorkspace -> {
      return DirectoryWorkspace.Companion.standard(
        filePath(
          env("THORG_WORKSPACE_DIR"),
        ),
      )
    }

    TypeOfWorkspaceDirForDemo.MarkdownFilesForTests -> {
      return DirectoryWorkspace.Companion.standard(
        filePath(
          env("THORG_ROOT"),
          "/submodules/markdown-files-for-tests",
        ),
      )
    }
  }
}
