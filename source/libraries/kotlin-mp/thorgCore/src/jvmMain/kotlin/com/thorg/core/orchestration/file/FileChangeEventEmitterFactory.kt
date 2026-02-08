package com.thorg.core.orchestration.file

import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.out.OutFactory
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.file.impl.FileChangeEventEmitterImpl

class FileChangeEventEmitterFactory {
  companion object {
    suspend fun createFileChangeEmitter(
      fileWatcher: FileWatcher,
      eventSystem: EventSystem,
      outFactory: OutFactory,
    ): FileChangeEventEmitterImpl {
      // History note:
      // We have refactored this away from being a singleton. Singleton here was causing
      // issues during testing, due to ThorgKernel being closed by one test which would cause
      // the directory watcher to be closed. Removing the singleton pattern from here has
      // resolved the integration testing issue.
      //
      // What was not clear at that time of resolution is why the other initialization was
      // not able to open the directory watcher to watch the directories.
      //
      // In general, we should strive for not having singletons that hijack the
      // responsibility of instance creation/management from the top level MAIN function.
      // And rather allow the instance management to be managed at the main function level
      // as would happen if we had a DI container.

      return FileChangeEventEmitterImpl(
        fileWatcher = fileWatcher,
        eventSystem = eventSystem,
        outFactory = outFactory,
      )
    }
  }
}
