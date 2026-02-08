package com.thorg.core.data.environment.directories

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.DirectoryImpl
import com.thorg.core.data.environment.directories.log.DirectoryLogs
import com.thorg.core.data.environment.directories.server.DirectoryWorkspaceServerTmp

/**
 * [$WORKSPACE_DIR/.thorg/tmp](thorg://notes/bd8lpwe6w6pv4c0trzcawds)
 *
 * Files that are NOT meant to be source controlled and NOT long-lived.
 *
 * $WORKSPACE_DIR/.thorg/tmp
 *  */
@AnchorPoint("anchor_point.zmfkE9Hrpycb7sYcWwLHkO4n.E")
class DirectoryThorgWorkspaceTmp(
  parent: DirectoryThorgDirInWorkspace,
) : DirectoryImpl(parent.resolve(DIR_NAME)) {
  companion object {
    const val DIR_NAME = "tmp"
  }

  val luceneIndexDir: DirectoryLuceneIndex
    get() = DirectoryLuceneIndex(this.resolveDirectory("lucene_index"))

  val logs: DirectoryLogs = DirectoryLogs(this)

  val server: DirectoryWorkspaceServerTmp = DirectoryWorkspaceServerTmp(this)
}
