package com.asgard.core.coroutines.impl

import com.asgard.core.coroutines.DispatcherProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

class DispatcherProviderJavascript : DispatcherProvider {
  override fun io(): CoroutineDispatcher = Dispatchers.IO

  override fun default(): CoroutineDispatcher {
    /**
     * Dispatchers.Default is not optimized for React Native because it defaults
     * to the same thread as the main thread. Assuming the same is true for Electron (though untested).
     *
     * This is because, in React Native, the main thread is responsible for making UI updates. Blocking the main
     * thread to run operations in Kotlin-land can cause the UI to freeze.
     *
     * For now, we default to IO as a work-around.
     */
    return Dispatchers.IO
  }
}
