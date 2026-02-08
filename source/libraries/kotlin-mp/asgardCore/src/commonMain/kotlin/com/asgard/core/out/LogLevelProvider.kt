package com.asgard.core.out

import kotlin.reflect.KClass

sealed interface LogLevelProvider {
  companion object {
    val LOG_ALWAYS = MostInclusiveLogLevelProvider()
    val DEBUG: LogLevelProvider = LogLevelProviderImpl(LogLevel.DEBUG)

    /** See [LogLevel.INFO_CHATTER] */
    val INFO_CHATTER: LogLevelProvider = LogLevelProviderImpl(LogLevel.INFO_CHATTER)

    /** See [LogLevel.INFO_VERBOSE] */
    val INFO_VERBOSE: LogLevelProvider = LogLevelProviderImpl(LogLevel.INFO_VERBOSE)
    val INFO: LogLevelProvider = LogLevelProviderImpl(LogLevel.INFO)
    val INFO_HIGHLIGHT: LogLevelProvider = LogLevelProviderImpl(LogLevel.INFO_HIGHLIGHT)
    val DATA_ERROR: LogLevelProvider = LogLevelProviderImpl(LogLevel.DATA_ERROR)
    val WARN: LogLevelProvider = LogLevelProviderImpl(LogLevel.WARN)
    val ERROR: LogLevelProvider = LogLevelProviderImpl(LogLevel.WARN)
  }

  fun shouldWeLog(
    logLevel: LogLevel,
    classHoldingOut: KClass<*>,
  ): Boolean

  fun getDefaultIncludeLogLevel(): LogLevel
}
