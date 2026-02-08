package com.thorg.core.sandboxThorg.impl

import com.asgard.core.data.value.HighlightTrait
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.file
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProviderImpl
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.console.SimpleConsoleOutFactory
import kotlinx.coroutines.runBlocking

private class DemoConstants {
  companion object {
    const val OUT_FILE = "/tmp/thorg_core_main_demo.jsonl"
  }
}

fun getOutFactoryForDemoBlocking(logLevel: LogLevel): OutFactory =
  runBlocking {
    getOutFactoryForDemo(logLevel)
  }

@Suppress("SameParameterValue")
suspend fun getOutFactoryForDemo(logLevel: LogLevel): OutFactory {
  val outFile = file(DemoConstants.Companion.OUT_FILE)
  outFile.delete()

  val outFactory =
    SimpleConsoleOutFactory.standard(
      shouldAddExtraNewLine = true,
      logLevelProvider =
        LogLevelProviderImpl(
          logLevel = logLevel,
        ),
    )

  outFactory
    .getOutForClass(OutFactory::class)
    .info(
      "Out factory created, in addition to console output will be written to a file.",
      Val(outFile, ValType.FILE, highlightedTrait = HighlightTrait.HIGHLIGHTED),
    )

  return outFactory
}
