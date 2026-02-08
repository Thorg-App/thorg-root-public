package com.thorg.core.data.config.workspaceJsonConfig

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.usercaused.AsgardUserCausedException
import com.asgard.core.file.FilePath

/**
 * Exception thrown when there are errors reading or writing workspace_config.json files.
 *
 * This is a user-caused exception as it typically indicates configuration issues
 * that need to be corrected by the user.
 */
class WorkspaceConfigException : AsgardUserCausedException {
  constructor(
    message: String,
    configFilePath: FilePath
  ) : super(
    message,
    Val(configFilePath, ValType.FILE_PATH_TYPED)
  )

  constructor(
    message: String,
    configFilePath: FilePath,
    cause: Throwable
  ) : super(
    message,
    cause,
    Val(configFilePath, ValType.FILE_PATH_TYPED)
  )
}
