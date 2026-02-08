package com.thorg.server.setup.util

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory

/**
 * Responsible for handing out file paths that are meant to be
 * used at setup such as log paths settings paths etc.  */
class SetupLevelFilePathsFactory(
  directoryWorkspace: DirectoryWorkspace,
) {
  val thorgUserDir: HomeThorgDirectory = HomeThorgDirectory.forCurrentUserOnDesktop()

  /**
   * Place the directory under home directory to make sure the user has write access
   * and be easily found by the user.
   *
   * Name it with hidden file syntax of .thorg so it's not overly in the way the user.
   *
   * Namespace by 'server' as we will have things like desktop app and vscode extension
   * go to the same directory
   *
   * Finally, segment directory by port so that we can run multiple servers at
   * the same time.
   * */
  private val thorgServerInstanceDir =
    directoryWorkspace
      .thorg
      .tmp
      .resolveDirectory("server")

  init {
    thorgServerInstanceDir.mkdirs()
  }

  // TODO: rotate logs.
  fun getOutFileForServerInstance(): File = thorgServerInstanceDir.resolve("out.jsonl")

  fun getLatestOutDirForDevelopment(): Directory = thorgServerInstanceDir.resolve("log_out_latest").toDirectory()
}
