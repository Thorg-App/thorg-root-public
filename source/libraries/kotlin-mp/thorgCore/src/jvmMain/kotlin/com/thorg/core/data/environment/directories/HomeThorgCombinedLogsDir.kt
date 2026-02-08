package com.thorg.core.data.environment.directories

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.DirectoryImpl

/**
 * [$HOME/.thorg/not-under-scm/combined-logs](thorg://notes/ar9j5kruvnzbtkzv82hpehy)
 * */
@AnchorPoint("anchor_point.KqRIHrgwvM6pj3T5H9ia5d6Q.E")
class HomeThorgCombinedLogsDir : DirectoryImpl {
  constructor(parent: NotUnderScmHomeDir) :
    super(parent.resolve("combined-logs"))
}
