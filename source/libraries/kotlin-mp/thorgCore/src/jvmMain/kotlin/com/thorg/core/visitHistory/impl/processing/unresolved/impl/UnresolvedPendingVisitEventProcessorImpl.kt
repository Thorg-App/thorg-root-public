package com.thorg.core.visitHistory.impl.processing.unresolved.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.retry.RetryableOperation
import com.thorg.core.Constants
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.data.core.Note
import com.thorg.core.index.FileIndexingResult
import com.thorg.core.index.IEnsureNoteIndexedLogic
import com.thorg.core.orchestration.file.FileReloadEventEnqueuer
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.data.ResolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker
import com.thorg.core.visitHistory.impl.processing.resolved.ResolvedPendingVisitEventProcessor
import com.thorg.core.visitHistory.impl.processing.unresolved.UnresolvedPendingVisitEventProcessor
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class UnresolvedPendingVisitEventProcessorImpl(
  private val coroutineScope: CoroutineScope,
  private val fileReloadEventEnqueuer: FileReloadEventEnqueuer,
  var ensureNoteIndexedLogic: IEnsureNoteIndexedLogic,
  val resolvedScheduler: ResolvedPendingVisitEventProcessor,
  val pathToNoteMap: PathToNoteMap,
  val visitationHistoryConfig: VisitationHistoryConfig,
  private val recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker,
  outFactory: OutFactory,
) : UnresolvedPendingVisitEventProcessor {
  val out = outFactory.getOutForClass(UnresolvedPendingVisitEventProcessorImpl::class)

  var isClosing: Boolean = false
  val unresolvedVisitChannel: UnresolvedVisitChannel = UnresolvedVisitChannel(outFactory)

  // Creating this
  val processor =
    UnresolvedVisitEventProcessor.createWithoutConsumerStart(
      coroutineScope,
      unresolvedVisitChannel,
      fileReloadEventEnqueuer,
      ensureNoteIndexedLogic,
      resolvedScheduler,
      pathToNoteMap,
      visitationHistoryConfig,
      recentlyCreatedNoteTracker,
      outFactory,
    )

  override suspend fun enqueue(unresolvedPendingVisitEvent: UnresolvedPendingVisitEvent) {
    if (isClosing) {
      out.info("skip_enqueue_unresolved_visit_event_processor_closing", unresolvedPendingVisitEvent.toVal())
      return
    }

    unresolvedVisitChannel.enqueueEventOntoChannel(unresolvedPendingVisitEvent)
  }

  override suspend fun enableConsumption() {
    processor.enableConsumption()
  }

  override suspend fun _protectedAwait() = unresolvedVisitChannel._protectedAwait()

  override suspend fun close() {
    // Signal to that we are closing to prevent accepting new events.
    isClosing = true

    // Wait to process any unresolved remaining events.
    unresolvedVisitChannel.await(Constants.VisitHistory.CLOSE_TIMEOUT_DURATION_UNCHIPPED)
  }
}

class UnresolvedVisitEventProcessor private constructor(
  val coroutineScope: CoroutineScope,
  val unresolvedVisitChannel: UnresolvedVisitChannel,
  private val fileReloadEventEnqueuer: FileReloadEventEnqueuer,
  var ensureNoteIndexedLogic: IEnsureNoteIndexedLogic,
  val resolvedScheduler: ResolvedPendingVisitEventProcessor,
  val visitationHistoryConfig: VisitationHistoryConfig,
  val pathToNoteMap: PathToNoteMap,
  private val recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker,
  outFactory: OutFactory,
) {
  val out = outFactory.getOutForClass(UnresolvedVisitEventProcessor::class)
  val hasStartedConsuming = atomic(false)
  val startConsumingMutex = Mutex()

  companion object {
    fun createWithoutConsumerStart(
      coroutineScope: CoroutineScope,
      unresolvedVisitChannel: UnresolvedVisitChannel,
      fileReloadEventEnqueuer: FileReloadEventEnqueuer,
      ensureNoteIndexedLogic: IEnsureNoteIndexedLogic,
      resolvedScheduler: ResolvedPendingVisitEventProcessor,
      pathToNoteMap: PathToNoteMap,
      visitationHistoryConfig: VisitationHistoryConfig,
      recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker,
      outFactory: OutFactory,
    ): UnresolvedVisitEventProcessor =
      UnresolvedVisitEventProcessor(
        coroutineScope,
        unresolvedVisitChannel,
        fileReloadEventEnqueuer,
        ensureNoteIndexedLogic,
        resolvedScheduler,
        visitationHistoryConfig,
        pathToNoteMap,
        recentlyCreatedNoteTracker,
        outFactory,
      )
  }

  /**
   * We mostly hold off on consuming events to make the
   * [recovery-after-SIGKILL](thorg://notes/sbpotq9gvvl45ti6wvld9o7)
   * implementation more robust. */
  @AnchorPoint("anchor_point.ZDn1GvUWmqjRAdpZqVXLUJM0.E")
  suspend fun enableConsumption() {
    startConsumingMutex.withLock {
      if (!hasStartedConsuming.value) {
        hasStartedConsuming.value = true

        coroutineScope.launch {
          unresolvedVisitChannel.startConsumingEventsBlocking(
            process = processWithRetry()::execute,
            onProcessFailure = { event, exc ->
              out.error(
                "failure_to_process_unresolved_visit_event",
                event.toVal(),
                Val(exc),
              )
            },
          )
        }
      }
    }
  }

  private fun processWithRetry(): RetryableOperation<UnresolvedPendingVisitEvent> =
    RetryableOperation(
      operation = { event ->
        process(event)
      },
      out = out,
      operationName = "process-unresolved-visit-event",
      inputValType = ValType.UNRESOLVED_VISIT_EVENT,
      retryDelayMs = Constants.VisitHistory.DELAY_ON_WRITE_RETRY_MILLIS,
    )

  private suspend fun process(unresolvedPendingVisitEvent: UnresolvedPendingVisitEvent) {
    enqueueVisitEventImpl(unresolvedPendingVisitEvent)

    // Enqueue reload event when leaving note to ensure up-to-date file content
    if (unresolvedPendingVisitEvent.action == VisitAction.UNFOCUS) {
      fileReloadEventEnqueuer.enqueueReload(unresolvedPendingVisitEvent.path)
    }
  }

  private suspend fun enqueueVisitEventImpl(unresolvedPendingVisitEvent: UnresolvedPendingVisitEvent) {
    val existingNote = pathToNoteMap.getNoteForFileIfExists(unresolvedPendingVisitEvent.path)

    if (existingNote != null) {
      // Fast path: Note already indexed
      enqueueForAlreadyIndexed(existingNote, unresolvedPendingVisitEvent)
    } else {
      // Need to index first
      indexAndEnqueue(unresolvedPendingVisitEvent)
    }
  }

  private suspend fun indexAndEnqueue(visitEvent: UnresolvedPendingVisitEvent) {
    val indexingResult =
      ensureNoteIndexedLogic.getOrIndex(visitEvent.path.absoluteNormalizedPathStr)

    enqueueVisitIfAble(indexingResult, visitEvent)
  }

  private suspend fun enqueueForAlreadyIndexed(
    existingNote: Note,
    unresolvedEvent: UnresolvedPendingVisitEvent,
  ) {
    // Note already indexed - enqueue visit
    enqueueVisitEventInternal(
      note = existingNote,
      action = unresolvedEvent.action,
      timestampMillisSinceEpoch = unresolvedEvent.timestampMillisSinceEpoch,
    )

    out.debug("enqueue_visit_event_previously_indexed") {
      listOf(
        unresolvedEvent.toVal(),
      )
    }
  }

  private suspend fun enqueueVisitIfAble(
    result: FileIndexingResult,
    request: UnresolvedPendingVisitEvent,
  ) {
    when (result) {
      is FileIndexingResult.Indexed -> {
        // Successfully indexed - enqueue visit
        enqueueVisitEventInternal(
          note = result.note,
          action = request.action,
          timestampMillisSinceEpoch = request.timestampMillisSinceEpoch,
        )

        out.debug("enqueue_visit_event_newly_indexed") {
          listOf(request.toVal())
        }
      }

      is FileIndexingResult.NotMarkdown -> {
        out.debug("skip_enqueue_visit_event_not_markdown") {
          listOf(request.toVal())
        }
      }

      is FileIndexingResult.NotInVault -> {
        out.debug("skip_enqueue_visit_event_not_in_vault") {
          listOf(request.toVal())
        }
      }

      is FileIndexingResult.ParseFailed -> {
        out.info("skip_enqueue_visit_event_parse_failed") {
          listOf(request.toVal())
        }
      }

      is FileIndexingResult.FileNotFound -> {
        out.debug("skip_enqueue_visit_event_file_not_found") {
          listOf(request.toVal())
        }
      }
    }
  }

  /**
   * Internal method to enqueue visit event.
   * Extracted for reuse between fast-path and newly-indexed cases.
   *
   * Applies [Override of Minimum visitation threshold on note creation](thorg://notes/2gw4dznqxnq0e48r230topw)
   * when the note was recently created.
   */
  @AnchorPoint("anchor_point.NxnYlkiwJQsv7dUgwvTAbczq.E")
  private suspend fun enqueueVisitEventInternal(
    note: Note,
    action: VisitAction,
    timestampMillisSinceEpoch: Long,
  ) {
    val minThresholdDurationOverride =
      if (action == VisitAction.FOCUS && recentlyCreatedNoteTracker.isRecentlyCreated(note.id)) {
        out.debug("focus_event_deemed_recently_created") {
          listOf(
            note.toVal(),
            Val(timestampMillisSinceEpoch, ValType.VISIT_EVENT_TIMESTAMP),
          )
        }
        0L
      } else {
        null
      }

    resolvedScheduler.enqueuePending(
      ResolvedPendingVisitEvent(
        noteId = note.id,
        action = action,
        timestampMillisSinceEpoch = timestampMillisSinceEpoch,
        minThresholdDurationOverrideMillis = minThresholdDurationOverride,
      ),
    )
  }
}
