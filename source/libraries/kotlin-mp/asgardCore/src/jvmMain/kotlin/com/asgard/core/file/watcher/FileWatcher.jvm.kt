package com.asgard.core.file.watcher

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.file.watcher.impl.DirectoryWatcherFileWatcherImpl
import com.asgard.core.file.watcher.impl.FileWatcherKfswatchImpl
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime

actual fun createFileWatcher(
  outFactory: OutFactory,
  dispatcherProvider: DispatcherProvider,
  appRuntime: AppRuntime,
): FileWatcher =
  when (appRuntime) {
    AppRuntime.JVM_NON_MOBILE -> DirectoryWatcherFileWatcherImpl(outFactory)
    AppRuntime.JVM_MOBILE -> FileWatcherKfswatchImpl.standard(outFactory, dispatcherProvider)
    AppRuntime.JAVASCRIPT -> FileWatcherKfswatchImpl.standard(outFactory, dispatcherProvider)
  }
