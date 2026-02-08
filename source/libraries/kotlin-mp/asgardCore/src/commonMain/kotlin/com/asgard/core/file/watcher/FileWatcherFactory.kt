package com.asgard.core.file.watcher

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.file.watcher.impl.FakeFileWatcherThatPretendsButDoesNotWatch
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime

interface FileWatcherFactory {
  fun newFileWatcher(
    outFactory: OutFactory,
    dispatcherProvider: DispatcherProvider,
    appRuntime: AppRuntime,
  ): FileWatcher
}

class RealFileWatcherFactory : FileWatcherFactory {
  override fun newFileWatcher(
    outFactory: OutFactory,
    dispatcherProvider: DispatcherProvider,
    appRuntime: AppRuntime,
  ): FileWatcher = createFileWatcher(outFactory, dispatcherProvider, appRuntime)
}

class FakeFileWatcherFactory : FileWatcherFactory {
  override fun newFileWatcher(
    outFactory: OutFactory,
    dispatcherProvider: DispatcherProvider,
    appRuntime: AppRuntime,
  ): FileWatcher = FakeFileWatcherThatPretendsButDoesNotWatch()
}
