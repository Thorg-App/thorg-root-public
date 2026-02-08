package com.asgard.core.coroutines.impl

import com.asgard.core.coroutines.DispatcherProvider
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Default implementation of DispatcherProvider for JVM.
 * This provider may be used for the Thorg dev server, but not for a React/Electron app. For
 * a Javascript-based app use case, see [DispatcherProviderJavascript].
 */
class DispatcherProviderJVM : DispatcherProvider {
  override fun io(): CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO

  override fun default(): CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default
}
