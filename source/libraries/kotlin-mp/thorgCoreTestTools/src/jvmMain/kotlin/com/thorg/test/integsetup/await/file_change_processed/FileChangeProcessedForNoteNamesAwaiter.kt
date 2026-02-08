package com.thorg.test.integsetup.await.file_change_processed

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.core.threading.collections.MutableSynchronizedMapToList
import com.asgard.core.threading.coordination.SyncFlags
import com.thorg.core.data.impl.NoteUtil
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.orchestration.events.data.ProcessingType
import com.thorg.testsetup.describe_spec.AwaitingEventListener
import kotlinx.coroutines.runBlocking

/**
 * @param ignoreEventsThatDontMatchRequestedNoteNames when this is true we will ignore events that
 * are outside the list of [[noteNamesToWaitFor]].
 * */
class FileChangeProcessedForNoteNamesAwaiter(
  outFactory: OutFactory,
  private val syncFlags: SyncFlags,
  private val noteNamesToWaitFor: List<String>,
  noteNamesToIgnore: Collection<String>,
  private val ignoreEventsThatDontMatchRequestedNoteNames: Boolean,
) : FileChangeProcessedAwaiter(),
  Awaitable,
  AwaitingEventListener {
  private val out = outFactory.getOutForClass(FileChangeProcessedForNoteNamesAwaiter::class)
  private val noteNamesToIgnoreSet = noteNamesToIgnore.toSet()

  private val processedEvents: MutableSynchronizedMapToList<String, StagedEntryProcessedEvent> =
    MutableSynchronizedMapToList()

  companion object {
    suspend fun create(
      noteNamesToWaitFor: List<String>,
      outFactory: OutFactory,
      ignoreEventsThatDontMatchNoteNames: Boolean = false,
      noteNamesToIgnore: Collection<String> = emptyList(),
    ): FileChangeProcessedForNoteNamesAwaiter {
      val syncFlags = SyncFlags(outFactory)

      noteNamesToWaitFor.forEach { noteName ->
        syncFlags.registerIncompleteFlag(noteName)
      }

      return FileChangeProcessedForNoteNamesAwaiter(
        outFactory,
        syncFlags,
        noteNamesToWaitFor,
        noteNamesToIgnore,
        ignoreEventsThatDontMatchNoteNames,
      )
    }
  }

  override suspend fun fileChangeProcessedHandler(event: StagedEntryProcessedEvent) {
    when (event.processingType) {
      ProcessingType.PROCESSED -> {
        val noteName =
          NoteUtil.extractNoteNameFromFilePath(
            event.processed.filePath,
          )

        if (noteNamesToIgnoreSet.contains(noteName)) {
          out.info(
            "Ignoring event as it is within note names to ignore set",
            Val(event, ValType.EVENT),
          )
        } else if (
          ignoreEventsThatDontMatchRequestedNoteNames &&
          !noteNamesToWaitFor.contains(noteName)
        ) {
          out.info(
            "Ignoring event as it does not match note names to wait for and ignore un-matching note names is enabled",
            Val(event, ValType.EVENT),
          )
        } else {
          syncFlags.completeFlag(noteName)

          processedEvents.addToList(
            event.processed.filePath.absoluteNormalizedPathStr,
            event,
          )
        }
      }

      ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT -> {
        throw IllegalStateException(
          "Unexpected event type: ${event.processingType}, we aren't expecting notes outside of vault with this awaiter at this time in tests. If this changes and we start using it we can refactor this test awaiter.",
        )
      }

      ProcessingType.NO_OP_DEEMED_NOT_MARKDOWN -> {
        throw IllegalStateException(
          "Unexpected event type: ${event.processingType}, we aren't expecting non markdown notes with this awaiter.",
        )
      }

      ProcessingType.NO_OP_COULD_NOT_SHALLOW_PARSE -> {
        throw IllegalStateException(
          "Unexpected event type: ${event.processingType}, we aren't expecting un-parsable notes with this awaiter.",
        )
      }
    }
  }

  override suspend fun _protectedAwait() {
    syncFlags.waitForFlags(noteNamesToWaitFor)
  }

  override fun toString(): String =
    runBlocking {
      val duplicatedValues = processedEvents.values().filter { it.size > 1 }
      "FileChangeProcessedForNoteNamesAwaiter: needs [${processedEvents.size()}/${noteNamesToWaitFor.size}] of " +
        "events with type ${ProcessingType.PROCESSED}. Duplicate events: [${duplicatedValues.size}]."
    }
}
