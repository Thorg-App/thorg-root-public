package com.thorg.core.data.environment.directories.server

import com.asgard.core.file.impl.DirectoryImpl
import com.thorg.core.data.environment.directories.DirectoryThorgWorkspaceTmp

/**
 * $WORKSPACE/.thorg/tmp/server
 * */
class DirectoryWorkspaceServerTmp(
  parent: DirectoryThorgWorkspaceTmp,
) : DirectoryImpl(parent.resolve("server")) {
  val instanceDir: DirectoryServerInstance
    get() = DirectoryServerInstance(this)
}

// Add a read-only 'isEvenLength' property to String
val DirectoryThorgWorkspaceTmp.serverDir: DirectoryWorkspaceServerTmp
  get() = DirectoryWorkspaceServerTmp(this)
