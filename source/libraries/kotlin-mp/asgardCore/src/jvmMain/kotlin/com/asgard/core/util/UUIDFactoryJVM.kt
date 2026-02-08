package com.asgard.core.util

class UUIDFactoryJVM : UUIDFactory {
  override fun randomUUID(): String =
    java.util.UUID
      .randomUUID()
      .toString()
}

private val uuidFactory: UUIDFactory = UUIDFactoryJVM()

actual fun uuidFactory(): UUIDFactory = uuidFactory
