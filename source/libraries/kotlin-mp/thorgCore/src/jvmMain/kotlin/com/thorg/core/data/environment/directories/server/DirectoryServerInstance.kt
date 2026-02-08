package com.thorg.core.data.environment.directories.server

import com.asgard.core.file.impl.DirectoryImpl
import com.thorg.core.data.environment.directories.file.PidFile

/**
 * Directory to hold files that are related to figuring out what instance of thorg server
 * could be running right now. To hold:
 * - [Thorg server PID-file](thorg://notes/87n02txobiwhvm41pel8rlb)
 * */
class DirectoryServerInstance(
  parent: DirectoryWorkspaceServerTmp,
) : DirectoryImpl(parent.resolve("instance")) {
  val pidFile: PidFile = PidFile(this)
}
