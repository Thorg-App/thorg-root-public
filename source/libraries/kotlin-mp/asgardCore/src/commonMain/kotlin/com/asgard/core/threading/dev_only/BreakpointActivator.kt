package com.asgard.core.threading.dev_only

/** Debugging tool to be able to place breakpoints after some condition has happened.
 *  */
object BreakpointActivator {
  fun activate() {
    isActive = true
  }

  fun isActive(): Boolean = isActive

  private var isActive = false
}
