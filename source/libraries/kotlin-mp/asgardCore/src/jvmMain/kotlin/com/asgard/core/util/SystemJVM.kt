package com.asgard.core.util

import com.asgard.core.exception.surface.EnvironmentSetupException
import java.lang.System as JSystem

class SystemJVM : System {
  override fun currentTimeMillis(): Long = JSystem.currentTimeMillis()

  override fun getEnvVariable(name: String): String? = JSystem.getenv(name)

  override fun getPropertyOrThrow(name: String): String =
    JSystem.getProperty(name)
      ?: throw EnvironmentSetupException("Property [$name] not found")

  override fun getPropertyOrNull(name: String): String? = JSystem.getProperty(name)

  override fun printToError(message: String) {
    JSystem.err.println(message)
  }
}

private val systemJvm: System = SystemJVM()

actual fun system(): System = systemJvm
