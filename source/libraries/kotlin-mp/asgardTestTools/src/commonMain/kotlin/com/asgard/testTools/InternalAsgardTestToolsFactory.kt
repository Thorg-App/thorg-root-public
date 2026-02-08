package com.asgard.testTools

import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.impl.console.SimpleConsoleOutFactory

class InternalAsgardTestToolsFactory {
  companion object {
    val outFactory =
      SimpleConsoleOutFactory.standard(
        logLevelProvider = LogLevelProvider.LOG_ALWAYS,
      )
  }
}
