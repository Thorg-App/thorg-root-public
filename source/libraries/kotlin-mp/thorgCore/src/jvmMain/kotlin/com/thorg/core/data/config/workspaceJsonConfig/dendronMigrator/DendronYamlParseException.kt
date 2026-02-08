package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.usercaused.AsgardUserCausedException
import com.asgard.core.file.FilePath

/**
 * Exception thrown when parsing dendron.yml fails.
 *
 * This is a user-caused exception as it typically results from malformed
 * or invalid dendron.yml configuration files.
 */
class DendronYamlParseException : AsgardUserCausedException {
  val filePath: FilePath?

  constructor(
    message: String,
    filePath: FilePath?,
  ) : super(
    message,
    Val(filePath?.absoluteNormalizedPathStr ?: "unknown", ValType.FILE_PATH_STRING),
  ) {
    this.filePath = filePath
  }

  constructor(
    message: String,
    filePath: FilePath?,
    cause: Throwable,
  ) : super(
    message,
    cause,
    Val(filePath?.absoluteNormalizedPathStr ?: "unknown", ValType.FILE_PATH_STRING),
  ) {
    this.filePath = filePath
  }
}
