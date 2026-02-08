package com.asgard.core.out

import kotlin.reflect.KClass

/**
 * Custom LogLevelProvider for testing
 */
class TestLogLevelProvider(
  private val minLogLevel: LogLevel = LogLevel.DEBUG,
) : LogLevelProvider {
  override fun shouldWeLog(
    logLevel: LogLevel,
    classHoldingOut: KClass<*>,
  ): Boolean = logLevel.logLevelNumValue >= minLogLevel.logLevelNumValue

  override fun getDefaultIncludeLogLevel(): LogLevel = minLogLevel
}
