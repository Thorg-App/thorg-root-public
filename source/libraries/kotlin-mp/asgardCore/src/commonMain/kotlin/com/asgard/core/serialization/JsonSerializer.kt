package com.asgard.core.serialization

interface JsonSerializer<T> {
  fun serialize(objectToSerialize: T): String

  fun deserialize(json: String): T
}
