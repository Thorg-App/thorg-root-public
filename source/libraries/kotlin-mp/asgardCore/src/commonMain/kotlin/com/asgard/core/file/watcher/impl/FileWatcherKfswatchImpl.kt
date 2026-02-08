package com.asgard.core.file.watcher.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.*
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.file.watcher.FileWatcherEvent
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import io.github.irgaly.kfswatch.KfsDirectoryWatcher
import io.github.irgaly.kfswatch.KfsDirectoryWatcherEvent
import io.github.irgaly.kfswatch.KfsEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** [kfswatch](thorg://notes/rta01bjfi52kftlv6ejtu98)
 *  (kotlin-mp mobile friendly) implementation of [[FileWatcher]]
 *
 *  Note this implementation hit scaling issues more info on this can be found
 *  [kfswatch Scaling Limit](thorg://notes/rb2oev1n311tgfi98c18pms)
 *  */
@AnchorPoint("anchor_point.zPA7CMD1Jp0u11YLUvLwXR3g")
class FileWatcherKfswatchImpl : FileWatcher {
  private val scope: CoroutineScope
  private val watcher: KfsDirectoryWatcher
  private val out: Out

  companion object {
    fun standard(
      outFactory: OutFactory,
      dispatcherProvider: DispatcherProvider,
    ): FileWatcherKfswatchImpl {
      TODO(
        "Enable the integration tests again; disabled as they were not stable under jenkins. Keeping the code so that any global refactorings get reflected. Look at [FileWatcherImplIntegTest] and the original commit of this todo to re-enable.",
      )

      // TODO: look into refactoring this into .IO() file watcher as that appeared to
      // cause some race condition failures in testing.
      // [Race Condition When Io Dispatcher Used for File Watcher](thorg://notes/1pxut2ejap7wyrd7oiwjy2i)
      // When looking at this make sure all the constructors are private and the only way to create is this method.

      // TODO: get the co-routine scope from parent
      // return FileWatcherKfswatchImpl(outFactory, ...))
      TODO(
        "return FileWatcherKfswatchImpl(outFactory, ...)), removed it as part of coroutine scope effort as it wasnt being used at the time. Pass in parent scope and tie the scope to parent scope so that cancellation of from parent scope propogates here.",
      )
    }
  }

  constructor(outFactory: OutFactory, scope: CoroutineScope) :
    this(outFactory, scope, KfsDirectoryWatcher(scope))

  constructor(outFactory: OutFactory, scope: CoroutineScope, watcher: KfsDirectoryWatcher) {
    this.out = outFactory.getOutForClass(FileWatcherKfswatchImpl::class)
    this.scope = scope
    this.watcher = watcher
  }

  override suspend fun addToWatchedDirectories(directories: List<Directory>) {
    out.info("Adding directories to watched list") {
      directories.map {
        Val(it, ValType.DIRECTORY)
      }
    }

    watcher.add(*directories.map { it.absoluteNormalizedPathStr }.toTypedArray())
  }

  override suspend fun startWatching(
    fileEventCallback: suspend (FileWatcherEvent) -> Unit,
    startedToWatchDirectoriesCallback: (suspend () -> Unit)?,
  ) {
    out.info("Starting to watch directories")

    scope.launch {
      watcher.onEventFlow.collect {
        fileEventCallback(mapKfsEventToAsgardEvent(it))
      }
    }

    // TODO: call 'startedToWatchDirectoriesCallback' when kfswatch has actually started to watch directories
    // I am not sure when 'startedToWatchDirectoriesCallback' should be called with
    // kfswatch. Hence, for now, I am not calling as it will be much more obvious if this
    // callback is not called rather than being called at the wrong time (which will be much
    // much less obvious to troubleshoot).
  }

  override suspend fun removeFromWatchedDirectories(directory: List<Directory>) {
    watcher.remove(*directory.map { it.absoluteNormalizedPathStr }.toTypedArray())
  }

  override suspend fun stopWatching() {
    watcher.close()
  }

  internal fun mapKfsEventToAsgardEvent(event: KfsDirectoryWatcherEvent): FileWatcherEvent =
    FileWatcherEvent(
      eventType =
        when (event.event) {
          KfsEvent.Create -> FileWatcherEventType.FileCreated
          KfsEvent.Modify -> FileWatcherEventType.FileModified
          KfsEvent.Delete -> FileWatcherEventType.FileDeleted
        },
      filePath = filePath("${event.targetDirectory}/${event.path}"),
    )
}
