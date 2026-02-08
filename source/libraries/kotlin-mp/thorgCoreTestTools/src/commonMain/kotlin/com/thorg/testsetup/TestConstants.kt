package com.thorg.testsetup

import com.asgard.core.platform.AppRuntime
import kotlin.time.Duration.Companion.seconds

class TestConstants {
  companion object {
    /** At the time of this writing non-mobile runtime will have a different file watcher
     *  ([[com.asgard.core.file.watcher.FileWatcher]])
     *  that is geared for being able to detect larger batches of files. */
    val TEST_APP_RUNTIME = AppRuntime.JVM_NON_MOBILE

    val WAITING_LOG_INTERVAL = 1.seconds
  }

  object Timeout {
    val POST_NOTE_CREATE_FOR_KERNEL_TO_SETTLE = 5.seconds
    val POST_NOTE_UPDATE_FOR_KERNEL_TO_SETTLE = 5.seconds
  }
}
