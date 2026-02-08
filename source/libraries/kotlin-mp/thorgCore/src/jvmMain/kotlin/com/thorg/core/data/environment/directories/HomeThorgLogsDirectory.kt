package com.thorg.core.data.environment.directories

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.DirectoryImpl

/**
 * [$HOME/.thorg/not-under-scm/logs](thorg://notes/02wql5oic78pqjncehu9ow2)
 * */
@AnchorPoint("anchor_point.xaG7LrQbIdtKqBCXSJzR18UP.E")
class HomeThorgLogsDirectory : DirectoryImpl {
  constructor(parent: NotUnderScmHomeDir) :
    super(parent.resolve("logs"))
}
