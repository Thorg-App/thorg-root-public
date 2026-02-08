package com.asgard.core.out

import kotlin.reflect.KClass

class MostInclusiveLogLevelProvider : LogLevelProvider {
  override fun shouldWeLog(
    logLevel: LogLevel,
    classHoldingOut: KClass<*>,
  ): Boolean = true

  override fun getDefaultIncludeLogLevel(): LogLevel = LogLevel.MOST_INCLUSIVE_LOG_LEVEL_VALUE
}
