@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out

import com.asgard.core.lifecycle.AsgardCloseable
import kotlin.reflect.KClass
import kotlin.time.Clock

/** Factory for creation of [Out]*/
interface OutFactory : AsgardCloseable {
  /**
   * Empty companion object is added to provide a hook-up for writing extension
   * methods on the OutFactory 'class'.
   *
   * Typical extension methods will work on instance, of a class/interface
   * This will allow creation of extension methods for a class. */
  companion object {
    val REAL_CLOCK = Clock.System
  }

  /**
   * Typically creates a new Out object that fits the class that will be holding it.
   *
   * However, it can also return an existing Out object, that fits the criteria.
   *
   *  @param classHoldingOut class that will be holding the newly created Out object.
   *  */
  fun getOutForClass(classHoldingOut: KClass<*>): Out

  /**
   * Sets the [[LogLevelProvider]] on the factory. This will affect subsequent
   * calls to [[getOutForClass]] and will NOT affect [[Out]] instances that have
   * been retrieved prior to this override. */
  fun setLogLevelProvider(logLevelProvider: LogLevelProvider)

  fun getLogLevelProvider(): LogLevelProvider
}
