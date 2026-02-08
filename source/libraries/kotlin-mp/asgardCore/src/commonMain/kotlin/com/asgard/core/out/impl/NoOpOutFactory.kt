package com.asgard.core.out.impl

import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.NoOpOut
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import kotlin.reflect.KClass

/** If you need to respect out consumers look at [com.asgard.core.out.sink.core.console.AlmostDevNullOutFactory] */
class NoOpOutFactory : OutFactory {
  override fun getOutForClass(classHoldingOut: KClass<*>): Out = NoOpOut()

  override fun setLogLevelProvider(logLevelProvider: LogLevelProvider) {}

  override fun getLogLevelProvider(): LogLevelProvider = LogLevelProvider.LOG_ALWAYS

  override suspend fun close() {
  }

  companion object {
    val INSTANCE = NoOpOutFactory()
  }
}
