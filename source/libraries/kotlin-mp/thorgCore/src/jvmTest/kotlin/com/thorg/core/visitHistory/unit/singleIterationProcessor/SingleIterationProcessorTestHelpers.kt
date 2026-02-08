package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.FakeNowProvider
import com.thorg.core.Constants
import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.data.ResolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.data.VisitPairWriteRequest
import com.thorg.core.visitHistory.impl.persistence.EnqueuerToVisitWriteChannel
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.SingleIterationProcessor

/**
 * Fake implementation of [VisitationHistoryConfig] for testing.
 */
class FakeVisitationHistoryConfig(
  private val minVisitationMillis: Long = 250L,
  private val autoUnfocusTtlMillis: Long = 5000L,
  private val inCloseVicinityMillis: Long = -10_000L,
) : VisitationHistoryConfig {
  override fun minVisitationMillis(): Long = minVisitationMillis

  override fun autoUnfocusTtlMillis(): Long = autoUnfocusTtlMillis

  override fun inCloseVicinityMillis(): Long = inCloseVicinityMillis

  override fun maxExpectedSizeOfVisitSequenceBuffer(): Int = Constants.VisitHistory.MAX_SIZE_OF_IN_MEMORY_VISIT_HISTORY_BUFFER
}

/**
 * Fake implementation of [EnqueuerToVisitWriteChannel] that captures written pairs.
 */
class FakeWriteEventsChannel : EnqueuerToVisitWriteChannel {
  private val _writtenRequests = mutableListOf<VisitPairWriteRequest>()

  val writtenRequests: List<VisitPairWriteRequest>
    get() = _writtenRequests.toList()

  override suspend fun enqueueForWrite(request: VisitPairWriteRequest) {
    _writtenRequests.add(request)
  }

  fun clear() {
    _writtenRequests.clear()
  }

  fun getRequestsForNote(noteId: NoteId): List<VisitPairWriteRequest> = _writtenRequests.filter { it.noteId == noteId }
}

/**
 * Helper to create [SingleIterationProcessor] for testing.
 *
 * Note: outFactory must be passed from test context (available in AsgardDescribeSpec).
 */
fun createTestProcessor(
  outFactory: OutFactory,
  nowProvider: FakeNowProvider = FakeNowProvider(),
  config: VisitationHistoryConfig = FakeVisitationHistoryConfig(),
  writeChannel: FakeWriteEventsChannel = FakeWriteEventsChannel(),
): Triple<SingleIterationProcessor, FakeNowProvider, FakeWriteEventsChannel> {
  val processor =
    SingleIterationProcessor(
      nowProvider = nowProvider,
      visitationHistoryConfig = config,
      writeEventsChannel = writeChannel,
      eventEmitter = null, // Unit tests don't need event emission
      outFactory = outFactory,
    )
  return Triple(processor, nowProvider, writeChannel)
}

/**
 * Helper to create test [ResolvedPendingVisitEvent].
 */
fun createTestEvent(
  noteId: NoteId,
  action: VisitAction,
  timestamp: Long,
  minThresholdOverride: Long? = null,
): ResolvedPendingVisitEvent =
  ResolvedPendingVisitEvent(
    noteId = noteId,
    action = action,
    timestampMillisSinceEpoch = timestamp,
    minThresholdDurationOverrideMillis = minThresholdOverride,
  )

/**
 * Helper to create FOCUS event.
 */
fun createFocusEvent(
  noteId: NoteId,
  timestamp: Long,
  minThresholdOverride: Long? = null,
): ResolvedPendingVisitEvent = createTestEvent(noteId, VisitAction.FOCUS, timestamp, minThresholdOverride)

/**
 * Helper to create UNFOCUS event.
 */
fun createUnfocusEvent(
  noteId: NoteId,
  timestamp: Long,
  minThresholdOverride: Long? = null,
): ResolvedPendingVisitEvent = createTestEvent(noteId, VisitAction.UNFOCUS, timestamp, minThresholdOverride)
