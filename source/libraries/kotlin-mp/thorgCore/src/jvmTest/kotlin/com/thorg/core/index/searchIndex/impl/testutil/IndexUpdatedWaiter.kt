package com.thorg.core.index.searchIndex.impl.testutil

import com.asgard.core.out.OutFactory
import com.asgard.testTools.util.TimeSpacedOrNoOpExecutor
import com.thorg.core.data.Workspace
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.testutil.wait
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class CountingChangesForTestFileChangeListener : EventListener {
  private val mutex = Mutex()
  var fileChangesDetected = 0

  override val sourceComponentName: String
    get() = "CountingChangesForTestFileChangeListener"

  // TODO: Now that we have file change processed we should monitor file change processed
  // instead of file change detected (which is the start of file change). Waiting for file
  // change processed will allow us to make the tests more robust.
  override val eventTypes: Set<EventType>
    get() = setOf(EventType.StagedEntryProcessed)

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = {
      mutex.withLock {
        fileChangesDetected++
      }
    }
}

/**
 * Class to help tests wait until index has finished processing the note updates
 * prior to running assertions.  */
class IndexUpdatedWaiter private constructor(
  private val thorgKernel: ThorgKernel,
  private val fileChangeListener: CountingChangesForTestFileChangeListener,
  private val outFactory: OutFactory,
  private val maxWaitTime: Duration = 30.seconds,
) {
  private val out = outFactory.getOutForClass(IndexUpdatedWaiter::class)
  private val pollSleepTimeMS = 10L

  companion object {
    suspend fun create(
      thorgKernel: ThorgKernel,
      outFactory: OutFactory,
      maxWaitTime: Duration = 30.seconds,
    ): IndexUpdatedWaiter {
      val fileChangeListener = CountingChangesForTestFileChangeListener()

      thorgKernel.registerEventListener(fileChangeListener)

      return IndexUpdatedWaiter(thorgKernel, fileChangeListener, outFactory, maxWaitTime)
    }
  }

  /** Waits until the needed files have finished processing. */
  suspend fun waitUntilFileChangesProcessed(
    neededFileChanges: Int,
    expectedNotesSize: Int? = null,
  ) {
    val startWaitTime = System.currentTimeMillis()

    val timeSpacedOrNoOpExecutor = TimeSpacedOrNoOpExecutor(1.seconds)

    while (fileChangeListener.fileChangesDetected < neededFileChanges) {
      delay(pollSleepTimeMS)

      timeSpacedOrNoOpExecutor.executeIfTimePassed {
        out.info(
          "Waiting for file changes to be processed. fileChangesDetected=[${fileChangeListener.fileChangesDetected}], neededFileChanges=[$neededFileChanges]",
        )
      }

      verifyWeHaventTimedOut(startWaitTime)
    }

    if (expectedNotesSize != null) {
      waitForIndexToUpdate(expectedNotesSize, thorgKernel.workspace())

      timeSpacedOrNoOpExecutor.executeIfTimePassed {
        out.info(
          "Waiting for index to update. expectedNotesSize=[$expectedNotesSize], " +
            "workspace.notes().size=[${thorgKernel.workspace().notes().size}] (maxWaitTime=[$maxWaitTime])",
        )
      }

      verifyWeHaventTimedOut(startWaitTime)
    }

    println("File changes processed in time. fileChangesDetected=[${fileChangeListener.fileChangesDetected}]")

    fileChangeListener.fileChangesDetected = 0
  }

  private fun verifyWeHaventTimedOut(startWaitTime: Long) {
    if (System.currentTimeMillis() - startWaitTime > maxWaitTime.inWholeMilliseconds) {
      val msg =
        "File changes not processed in time (maxWaitTime=[$maxWaitTime]), fileChangesDetected=[$fileChangeListener.fileChangesDetected]"

      // Reset the counter for good measure of cleaning up state prior to erroring out.
      fileChangeListener.fileChangesDetected = 0

      throw IllegalStateException(msg)
    }
  }

  private fun waitForIndexToUpdate(
    expectedNotesSize: Int,
    workspace: Workspace,
    maxWaitTimeMs: Long = 500L,
  ) {
    wait(pollSleepTimeMS, maxWaitTimeMs).until {
      runBlocking {
        isNotesSizeForWorkspaceCorrect(expectedNotesSize, workspace)
      }
    }
  }

  private suspend fun isNotesSizeForWorkspaceCorrect(
    expectedNotesSize: Int,
    workspace: Workspace,
  ): Boolean = workspace.notes().size == expectedNotesSize
}
