package com.thorg.server.setup.startup.factory.micronaut

import com.asgard.core.platform.AppRuntime
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import io.micronaut.context.annotation.Factory
import jakarta.inject.Singleton

/**
 * Factory to register [AppRuntime] as a Micronaut bean.
 *
 * This allows [AppRuntime] to be injected into other Micronaut-managed
 * components (controllers, services, etc.) without requiring them to
 * depend on [PreMicronautStartupData].
 */
@Factory
class AppRuntimeFactory(
  @Suppress("MnInjectionPoints") private val startupData: PreMicronautStartupData,
) {
  /**
   * Provides the [AppRuntime] instance configured during pre-Micronaut startup.
   *
   * For thorg-server, this will be [AppRuntime.JVM_NON_MOBILE].
   */
  @Singleton
  fun appRuntime(): AppRuntime = startupData.appRuntime
}
