package com.asgard.core.out

import com.asgard.core.out.LogLevel.Companion.MOST_INCLUSIVE_LOG_LEVEL_VALUE
import kotlin.reflect.KClass

/**
 * Note Singleton instance of this object
 * should exist in the app to be able to tweak it.
 * */
class LogLevelProviderImpl(
  private val logLevel: LogLevel = MOST_INCLUSIVE_LOG_LEVEL_VALUE,
) : LogLevelProvider {
  override fun getDefaultIncludeLogLevel(): LogLevel = logLevel

  override fun shouldWeLog(
    logLevel: LogLevel,
    classHoldingOut: KClass<*>,
  ): Boolean = getDefaultIncludeLogLevel().shouldWeLog(logLevel)
}
