package com.thorg.core.data.environment.directories

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.DirectoryImpl
import com.asgard.core.out.OutFactory
import com.asgard.git.GitIgnoreFile

/**
 * [Thorg Directory (.thorg)](thorg://notes/cwa47cpquo4v899advakgt7)
 *
 * This is the directory that will contain thorg specific files.
 *
 * And will live under $WORKSPACE_DIR/.thorg
 *
 * This directory will contain two types of files:
 * 1) those that are envisioned to be source-controlled and long-lived like visitation history and
 * 2) ephemeral files like lucene search index, and logs.
 * */
@AnchorPoint("anchor_point.4or1uHet6I14CUgCaom6M8Ke")
class DirectoryThorgDirInWorkspace(
  filePath: FilePath,
) : DirectoryImpl(filePath) {
  constructor(directory: Directory) : this(directory.path)

  val tmp: DirectoryThorgWorkspaceTmp = DirectoryThorgWorkspaceTmp(this)

  val dataDir: DirectoryThorgWorkspaceData = DirectoryThorgWorkspaceData(this)
}

/**
 * [Thorg Directory (.thorg)](thorg://notes/cwa47cpquo4v899advakgt7)/data
 *
 * Files that are meant to be source controlled and long-lived.
 *
 * $WORKSPACE_DIR/.thorg/data
 *  */
class DirectoryThorgWorkspaceData(
  parent: DirectoryThorgDirInWorkspace,
) : DirectoryImpl(parent.resolve("data"))

class DirectoryThorgDirInWorkspacePreparator(
  // Inject OutFactory for logging and dependency injection
  private val outFactory: OutFactory,
) {
  suspend fun prepare(directoryWorkspace: Directory): DirectoryThorgDirInWorkspace {
    val thorgDir = DirectoryThorgDirInWorkspace(directoryWorkspace.resolveDirectory(".thorg"))

    // Let's make sure the directories we care about exist.
    thorgDir.mkdirs()
    thorgDir.tmp.mkdirs()
    thorgDir.dataDir.mkdirs()

    // Ensure the entry exists in the .gitignore file
    GitIgnoreFile(thorgDir, outFactory)
      .ensureEntryExists(
        // Do not add /* after the directory name, "tmp/" ignores tmp direct and all its contents.
        // While "tmp/*" ignores only files directly under tmp directory.
        entry = "${thorgDir.tmp.name}/",
        comment = "# Ignore all files under ${thorgDir.tmp.name} directory.",
      )

    return thorgDir
  }
}
