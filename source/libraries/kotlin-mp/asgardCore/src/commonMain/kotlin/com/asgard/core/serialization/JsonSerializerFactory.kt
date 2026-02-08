package com.asgard.core.serialization

interface JsonSerializerFactory {
  fun getSerializer(): JsonSerializer<*>
}
