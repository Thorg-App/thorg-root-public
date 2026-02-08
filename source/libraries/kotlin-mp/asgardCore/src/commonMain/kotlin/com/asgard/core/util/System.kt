package com.asgard.core.util

import com.asgard.core.util.time.RealTimeProvider
import com.asgard.core.util.time.TimeProvider

interface System {
  fun currentTimeMillis(): Long

  fun getEnvVariable(name: String): String?

  fun getPropertyOrThrow(name: String): String

  fun getPropertyOrNull(name: String): String?

  fun printToError(message: String)
}

expect fun system(): System

class FakeSystem(
  val timeProvider: TimeProvider = RealTimeProvider(),
  val envMap: Map<String, String> = emptyMap(),
  val propertyMap: Map<String, String> = emptyMap(),
  val errorMessages: MutableList<String> = mutableListOf(),
) : System {
  override fun currentTimeMillis(): Long = timeProvider.currentMillis()

  override fun getEnvVariable(name: String): String? = envMap[name]

  override fun getPropertyOrThrow(name: String): String =
    propertyMap[name]
      ?: throw IllegalArgumentException("Property [$name] not found")

  override fun getPropertyOrNull(name: String): String? = propertyMap[name]

  override fun printToError(message: String) {
    errorMessages.add(message)
  }
}
