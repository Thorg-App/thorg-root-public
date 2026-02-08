package com.thorg.server.controller.dev.opener.impl

import com.asgard.core.processRunner.ProcessRunner
import com.thorg.server.controller.dev.opener.EditorOpener
import com.thorg.server.controller.dev.opener.FileWithLine

class IntelliJOpener(
  private val processRunner: ProcessRunner,
) : EditorOpener {
  override suspend fun openFile(filePath: String) {
    val command = arrayOf("idea", filePath)
    processRunner.runProcess(*command)
  }

  override suspend fun openFileAtLine(fileWithLine: FileWithLine) {
    val command = arrayOf("idea", "--line", fileWithLine.line.toString(), fileWithLine.file.absoluteNormalizedPathStr)
    processRunner.runProcess(*command)
  }
}
