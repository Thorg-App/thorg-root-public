package com.asgard.core.serialization

import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual

/**
 * JVM-specific serializers module.
 * Provides serializers for JVM-specific types like java.time.Instant and java.net.URI.
 */
actual fun platformSerializersModule(): SerializersModule =
  SerializersModule {
    contextual(JavaTimeInstantSerializer)
    contextual(URISerializer)
  }
