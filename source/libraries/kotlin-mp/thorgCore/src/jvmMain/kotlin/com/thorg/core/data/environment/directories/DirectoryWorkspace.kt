package com.thorg.core.data.environment.directories

import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.core.file.directory
import com.asgard.core.file.impl.DirectoryImpl
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.NoOpOutFactory

/**
 *  Class which represents workspace directory (the one above the vaults).
 *
 *  Added for type safety and easier navigation.
 *
 *  [Workspace](thorg://notes/37fx82rdmgup4t2m3bdz145)
 *  */
class DirectoryWorkspace private constructor(
  filePath: FilePath,
  val thorg: DirectoryThorgDirInWorkspace,
) : DirectoryImpl(filePath) {
  companion object {
    suspend fun standard(directory: Directory) = standard(directory.path)

    suspend fun standard(filePath: FilePath): DirectoryWorkspace =
      DirectoryWorkspacePreparator().prepare(
        filePath,
      )

    /** The main preparation this will do is get [DirectoryThorgDirInWorkspace]
     *  ready so we can have a place to log out lines etc..
     *
     *  @param outFactory note we aim to use [DirectoryThorgDirInWorkspace] for logging
     *  when we call this method we do not yet have the place for our out logs. Hence,
     *  give that this class is aimed to be low complexity the approach is aimed to
     *  to just use [NoOpOutFactory]*/
    private class DirectoryWorkspacePreparator(
      private val outFactory: OutFactory = NoOpOutFactory(),
    ) {
      /** Prepares [DirectoryWorkspace] with [DirectoryThorgDirInWorkspace] that is ready to use. */
      suspend fun prepare(filePath: FilePath) =
        DirectoryWorkspace(
          filePath,
          DirectoryThorgDirInWorkspacePreparator(outFactory).prepare(
            directory(filePath),
          ),
        )
    }
  }
}
