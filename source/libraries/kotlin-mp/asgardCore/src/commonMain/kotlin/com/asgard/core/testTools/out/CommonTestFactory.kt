package com.asgard.core.testTools.out

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.LogLevelProviderImpl
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.console.SimpleConsoleOutFactory
import kotlin.reflect.KClass

@AnchorPoint("anchor_point.774AW1tYGfpL7E7B8afmXTxT") // TODO rename
class CommonTestFactory {
  companion object {
    fun out(kClass: KClass<*>): Out = outFactory().getOutForClass(kClass)

    /** Creates OutFactory, OutFactory implementation that is currently preferred for tests. */
    fun outFactory(): OutFactory =
      SimpleConsoleOutFactory.standard(
        logLevelProvider = LogLevelProviderImpl(),
      )
  }
}
