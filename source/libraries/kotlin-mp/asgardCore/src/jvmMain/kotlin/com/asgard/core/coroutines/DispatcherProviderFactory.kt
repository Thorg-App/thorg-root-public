package com.asgard.core.coroutines

import com.asgard.core.coroutines.impl.DispatcherProviderJVM
import com.asgard.core.coroutines.impl.DispatcherProviderJavascript
import com.asgard.core.platform.AppRuntime

private class DispatcherProviderFactory {
  companion object {
    val providerJavascript by lazy { DispatcherProviderJavascript() }
    val providerJVM by lazy { DispatcherProviderJVM() }
  }
}

actual fun dispatcherProvider(runtime: AppRuntime): DispatcherProvider =
  when (runtime) {
    AppRuntime.JAVASCRIPT -> DispatcherProviderFactory.providerJavascript
    AppRuntime.JVM_MOBILE -> DispatcherProviderFactory.providerJVM
    AppRuntime.JVM_NON_MOBILE -> DispatcherProviderFactory.providerJVM
  }
