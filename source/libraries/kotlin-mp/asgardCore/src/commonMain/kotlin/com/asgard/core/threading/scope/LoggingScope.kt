package com.asgard.core.threading.scope

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.CoroutineContext

/**
 * Separate from [TopCoroutineScope] so that when [TopCoroutineScope]
 * is shutting down this scope can still function.*/
class LoggingScope private constructor(
  override val coroutineContext: CoroutineContext,
  val logBackup: LogBackup,
) : CoroutineScope {
  companion object {
    fun create(
      dispatcherProvider: DispatcherProvider,
      logBackup: LogBackup,
    ): LoggingScope {
      // Use IO dispatcher for logging to avoid blocking main threads
      val dispatcher = dispatcherProvider.io()

      // SupervisorJob ensures one log failure doesn't cascade
      val job = SupervisorJob()

      // Handler of co-routine failures (Note it has some gotcha's such as not catching async failures)
      // See for more info: [CoroutineExceptionHandler](http://www.glassthought.com/notes/dha652iji2sw7owxhm583jm)
      //
      // We will log exception info to our backup log.
      val exceptionHandler =
        CoroutineExceptionHandler { _, exception ->
          runBlocking {
            logBackup.backupLogException(
              exception,
              "Coroutine exception caught in LoggingScope CoroutineExceptionHandler",
            )
          }
        }

      return LoggingScope(dispatcher + job + exceptionHandler, logBackup)
    }
  }
}
