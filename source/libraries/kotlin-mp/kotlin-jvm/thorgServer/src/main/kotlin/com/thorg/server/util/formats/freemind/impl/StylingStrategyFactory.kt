package com.thorg.server.util.formats.freemind.impl

import com.thorg.server.util.formats.freemind.style.strategy.StylingStrategy
import com.thorg.server.util.formats.freemind.style.strategy.impl.SimpleStylingStrategy
import io.micronaut.context.annotation.Factory
import jakarta.inject.Singleton

@Factory
class StylingStrategyFactory {
  @Singleton
  fun getStylingStrategy(): StylingStrategy = SimpleStylingStrategy()
}
