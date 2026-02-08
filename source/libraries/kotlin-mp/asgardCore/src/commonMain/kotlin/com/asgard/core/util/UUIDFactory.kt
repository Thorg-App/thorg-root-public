package com.asgard.core.util

interface UUIDFactory {
  /** Creates random UUID string. Expected to be globally unique. */
  fun randomUUID(): String
}

expect fun uuidFactory(): UUIDFactory
