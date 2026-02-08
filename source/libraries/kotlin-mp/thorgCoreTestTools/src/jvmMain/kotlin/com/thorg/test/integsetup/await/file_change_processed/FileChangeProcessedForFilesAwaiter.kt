package com.thorg.test.integsetup.await.file_change_processed

import com.asgard.core.file.FilePath
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.core.threading.coordination.SyncFlags
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.orchestration.events.data.ProcessingType
import com.thorg.testsetup.describe_spec.AwaitingEventListener
import kotlinx.coroutines.runBlocking

/**
 * Class to wait for file paths to receive a [[StagedEntryProcessedEvent]].
 *
 * Use [[FileChangeProcessedForFilesAwaiter.create]] to create an instance of
 * this class.
 *
 * In initial implementation will ignore de-duplicated events and only
 * count actual processed events. */
class FileChangeProcessedForFilesAwaiter(
  outFactory: OutFactory,
  private val syncFlags: SyncFlags,
  private val pathsToWaitFor: List<FilePath>,
) : FileChangeProcessedAwaiter(),
  Awaitable,
  AwaitingEventListener {
  private val out = outFactory.getOutForClass(FileChangeProcessedForFilesAwaiter::class)
  private val processedEvents: MutableSynchronizedList<StagedEntryProcessedEvent> = MutableSynchronizedList()
  private val duplicateEvents: MutableSynchronizedList<StagedEntryProcessedEvent> = MutableSynchronizedList()
  private val noOpEventsDueToOutOfVault: MutableSynchronizedList<StagedEntryProcessedEvent> = MutableSynchronizedList()
  private val noOpEventDuetoNotMarkdown: MutableSynchronizedList<StagedEntryProcessedEvent> = MutableSynchronizedList()
  private val noOpEventDueToCouldNotShallowParse: MutableSynchronizedList<StagedEntryProcessedEvent> =
    MutableSynchronizedList()

  companion object {
    suspend fun create(
      pathsToWaitFor: List<FilePath>,
      outFactory: OutFactory,
    ): FileChangeProcessedForFilesAwaiter {
      val syncFlags = SyncFlags(outFactory)

      pathsToWaitFor.forEach { path ->
        syncFlags.registerIncompleteFlag(path.absoluteNormalizedPathStr)
      }

      return FileChangeProcessedForFilesAwaiter(outFactory, syncFlags, pathsToWaitFor)
    }
  }

  override suspend fun fileChangeProcessedHandler(event: StagedEntryProcessedEvent) {
    when (event.processingType) {
      ProcessingType.PROCESSED -> {
        syncFlags.completeFlag(event.processed.filePath.absoluteNormalizedPathStr)
        processedEvents.add(event)
      }

      ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT -> {
        noOpEventsDueToOutOfVault.add(event)
        // Discard this event.
      }

      ProcessingType.NO_OP_DEEMED_NOT_MARKDOWN -> {
        noOpEventDuetoNotMarkdown.add(event)
      }

      ProcessingType.NO_OP_COULD_NOT_SHALLOW_PARSE -> {
        noOpEventDueToCouldNotShallowParse.add(event)
      }
    }
  }

  override suspend fun _protectedAwait() {
    syncFlags.waitForFlags(pathsToWaitFor.map { it.absoluteNormalizedPathStr })
  }

  override fun toString(): String =
    runBlocking {
      "FileChangeProcessedForFilesAwaiter: needs [${processedEvents.size()}/${pathsToWaitFor.size}] of " +
        "events with type ${ProcessingType.PROCESSED}. Duplicate events: [${duplicateEvents.size()}]. " +
        "No-Op events due to out of vault [${noOpEventsDueToOutOfVault.size()}], No-Op due to non markdown=[${noOpEventDuetoNotMarkdown.size()}], no-op due to non parseable=[${noOpEventDueToCouldNotShallowParse.size()}]."
    }
}
