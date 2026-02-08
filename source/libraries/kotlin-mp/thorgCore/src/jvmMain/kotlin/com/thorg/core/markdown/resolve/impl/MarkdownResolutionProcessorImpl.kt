package com.thorg.core.markdown.resolve.impl

import com.asgard.core.out.OutFactory
import com.asgard.core.threading.parallel.ParallelExecutor
import com.asgard.core.threading.parallel.runInParallel
import com.thorg.core.Constants
import com.thorg.core.data.core.Note
import com.thorg.core.index.fileChangeProcessor.data.RemovedNotes
import com.thorg.core.index.fileChangeProcessor.data.UpsertedNotes
import com.thorg.core.markdown.resolve.MarkdownResolutionProcessor
import com.thorg.core.markdown.resolve.data.toNoteProcessingUnsuccessful
import com.thorg.core.orchestration.config.ThorgConfigManager
import kotlin.math.max
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class MarkdownResolutionProcessorImpl(
  val singleNoteResolutionProcessor: SingleNoteResolutionProcessor,
  thorgConfigManager: ThorgConfigManager,
  outFactory: OutFactory,
) : MarkdownResolutionProcessor {
  private val out = outFactory.getOutForClass(MarkdownResolutionProcessorImpl::class)
  private val timeoutCalculator = TimeoutCalculator(thorgConfigManager)

  override suspend fun process(
    upsertedNotes: UpsertedNotes,
    removedNotes: RemovedNotes,
  ) {
    // We should first process deletion of notes and then addition of notes.
    // If we were to first process upserts and the deletes then in the case
    // of a note move, we can end up with a case where the first process
    // the upsert, and then deletion event knocks out the relationships.
    // In the case of a file move the events that we get from [Directory Watcher](thorg://notes/7qhk23wq2k6wkehzvjvakm2)
    // are as follows:
    // FileDeleted: for original path
    // FileCreated & FileModified: For the new path back to back.
    // This can be seen behaviorally in rename note test.
    this.processDeleted(
      removedNotes,
    )
    this.processAddedOrModified(
      upsertedNotes,
    )
  }

  /**
   * [Added Modified Flowchart (Multi Part)](thorg://notes/gt4zjtnrslwqs1ld77jht1y)
   * */
  override suspend fun processAddedOrModified(upsertedNotes: UpsertedNotes) {
    // NOTE: We want to avoid loading all Markdown AST into memory to avoid an unnecessary memory spike.
    // Instead, we will load them into memory as we process them, and let go of them to allow
    // the garbage collector to clean ASTs up from memory.
    val processed =
      upsertedNotes.notes.runInParallel(
        functionToParallelize = { note ->
          singleNoteResolutionProcessor.processAddedOrModified(note)
        },
        timeout = timeoutCalculator.calculateTimeout(upsertedNotes),
      )

    logWarnIfHasUnsuccessful(processed, "Added/Modified")
  }

  private suspend fun processDeleted(removedNotes: RemovedNotes) {
    val processed =
      removedNotes.notes.runInParallel(
        functionToParallelize = { note ->
          singleNoteResolutionProcessor.processRemoved(note)
        },
        timeout = timeoutCalculator.calculateTimeout(removedNotes),
      )

    logWarnIfHasUnsuccessful(processed, "Added/Modified")
  }

  private suspend fun logWarnIfHasUnsuccessful(
    processed: ParallelExecutor.InputAwareResult<Note, Unit>,
    logStringTypeOfProcessing: String,
  ) {
    if (processed.unsuccessful.isNotEmpty()) {
      // I am thinking that this should be a WARN as we should gracefully process
      // malformed markdown, rather than throwing exceptions and completely failing
      // processing.
      out.warn(
        "[$logStringTypeOfProcessing][${processed.unsuccessful.size}/${processed.size}] did not succeed markdown resolution.",
        processed.unsuccessful.map {
          it.toNoteProcessingUnsuccessful().toVal()
        },
      )
    }
  }
}

private class TimeoutCalculator(
  private val thorgConfigManager: ThorgConfigManager,
) {
  fun calculateTimeout(upsertedNotes: UpsertedNotes): Duration = calculateTimeoutImpl(upsertedNotes.notes.size)

  fun calculateTimeout(removedNotes: RemovedNotes): Duration = calculateTimeoutImpl(removedNotes.notes.size)

  private fun calculateTimeoutImpl(noteSize: Int): Duration {
    // Related note for some data:
    // [Markdown parsing Benchmark](thorg://notes/kj5up9m730ho9u0lneduq0u)
    return max(
      thorgConfigManager.timeoutConfig().markdownParseTimeout.minTimeoutForParseMillis,
      noteSize * Constants.Timeout.MarkdownParse.TIMEOUT_PER_NOTE_MILLIS,
    ).milliseconds
  }
}
