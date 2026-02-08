package com.asgard.core.demo

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProviderImpl
import com.asgard.core.out.impl.console.SimpleConsoleOutFactory

suspend fun main(args: Array<String>) {
  val outFactory =
    SimpleConsoleOutFactory.standard(
      logLevelProvider = LogLevelProviderImpl(LogLevel.DEBUG),
    )

  val out = outFactory.getOutForClass(SimpleConsoleOutFactory::class)

  out.info(
    "message-1",
    mapOf(
      LogLevel.INFO to { listOf(Val("info-name", ValType.VAULT_NAME)) },
      LogLevel.DEBUG to { listOf(Val("debug-name", ValType.VAULT_NAME)) },
    ),
  )
}
