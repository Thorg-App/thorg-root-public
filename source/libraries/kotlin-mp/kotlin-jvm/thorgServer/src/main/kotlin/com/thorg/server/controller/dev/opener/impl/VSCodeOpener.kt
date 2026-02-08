package com.thorg.server.controller.dev.opener.impl

import com.asgard.core.processRunner.ProcessRunner
import com.thorg.server.controller.dev.opener.EditorOpener
import com.thorg.server.controller.dev.opener.FileWithLine

class VSCodeOpener(
  private val processRunner: ProcessRunner,
) : EditorOpener {
  override suspend fun openFile(filePath: String) {
    val command = arrayOf("code", "-g", filePath)
    processRunner.runProcess(*command)
  }

  override suspend fun openFileAtLine(fileWithLine: FileWithLine) {
    val command = arrayOf("code", "-g", "${fileWithLine.file.absoluteNormalizedPathStr}:${fileWithLine.line}")
    processRunner.runProcess(*command)
  }
}
