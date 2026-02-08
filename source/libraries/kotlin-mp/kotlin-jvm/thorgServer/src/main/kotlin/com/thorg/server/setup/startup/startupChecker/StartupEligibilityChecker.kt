package com.thorg.server.setup.startup.startupChecker

import com.asgard.core.lifecycle.AsgardCloseable

interface StartupEligibilityChecker : AsgardCloseable {
  suspend fun performStartupCheck()

  val isNoOp: Boolean
}

class NoOpStartupEligibilityChecker : StartupEligibilityChecker {
  override suspend fun performStartupCheck() {
  }

  override val isNoOp: Boolean
    get() = true

  override suspend fun close() {
  }
}
