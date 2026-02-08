package com.asgard.testTools.extensionMethods

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.asgard.core.processRunner.ProcessRunner
import io.kotest.common.runBlocking

/**
 * [File.openInIntellij](thorg://notes/pchg9kv8x4ryjsyfkpgzai2)
 *
 * Pre-Req intellij (idea) command is on your $PATH
 * */
@AnchorPoint("anchor_point.pchg9kv8x4ryjsyfkpgzai2")
fun File.openInIntellij(outFactory: OutFactory) {
  runBlocking {
    ProcessRunner.standard(outFactory).runProcess(
      "idea",
      this.absoluteNormalizedPathStr,
    )
  }
}
