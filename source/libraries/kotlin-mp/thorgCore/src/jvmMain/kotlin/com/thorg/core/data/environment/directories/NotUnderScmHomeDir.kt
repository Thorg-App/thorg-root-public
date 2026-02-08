package com.thorg.core.data.environment.directories

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.DirectoryImpl

/**
 * [$HOME/.thorg/not-under-scm](thorg://notes/slpbh6ww5zpe8d8554j3dhh)
 *
 * Lives under [HomeThorgDirectory]
 * */
@AnchorPoint("anchor_point.jQ7Js0xI0u3GD2BTxSdcwicC.E")
class NotUnderScmHomeDir : DirectoryImpl {
  constructor(parent: HomeThorgDirectory) :
    super(parent.resolve(DIR_NAME))

  val logs: HomeThorgLogsDirectory = HomeThorgLogsDirectory(this)
  val combinedLogs: HomeThorgCombinedLogsDir = HomeThorgCombinedLogsDir(this)

  companion object {
    const val DIR_NAME = "not-under-scm"
  }
}
