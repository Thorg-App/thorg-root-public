package com.thorg.server.setup.startup.micronautOverride

import io.micronaut.context.env.Environment
import io.micronaut.runtime.Micronaut

/**
 * [CustomMicronaut] allows us to override [Micronaut.handleStartupException]
 *
 * We want to override [handleStartupException] so that we are able to
 * log it on startup instead of micronaut outputting it to STDOUT and
 * exiting.
 *
 * ### Related doc.
 * [Allow startup exceptions to be caught · Issue #9147 · micronaut-projects/micronaut-core](https://github.com/micronaut-projects/micronaut-core/issues/9147)
 * */
class CustomMicronaut : Micronaut() {
  override fun handleStartupException(
    environment: Environment?,
    exception: Throwable?,
  ) {
    if (exception != null) {
      throw exception
    } else {
      super.handleStartupException(environment, exception)
    }
  }

  companion object {
    fun build(vararg args: String?): Micronaut = CustomMicronaut().args(*args)
  }
}
