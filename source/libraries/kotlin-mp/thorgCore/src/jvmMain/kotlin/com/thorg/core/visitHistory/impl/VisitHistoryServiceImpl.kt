package com.thorg.core.visitHistory.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.TimeProvider
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.Vault
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.visitHistory.VisitHistoryService
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.data.LastVisitPairsCache
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitPairsBundle
import com.thorg.core.visitHistory.data.VisitPair
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryChannelPersister
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryFileLocator
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryPersistenceLayer
import com.thorg.core.visitHistory.impl.persistence.VisitWriteChannel
import com.thorg.core.visitHistory.impl.processing.resolved.ResolvedPendingVisitEventProcessor
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.SequencedResolvedPendingVisitEventProcessor
import com.thorg.core.visitHistory.impl.processing.unresolved.UnresolvedPendingVisitEventProcessor
import kotlinx.coroutines.CoroutineScope
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

/**
 * [VisitHistoryService](thorg://notes/cs5tulj0k79ea1j9uoa5jzl)
 *
 * Implementation of [VisitHistoryService] to power
 * [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby)
 *
 * Key components:
 * - [UnresolvedPendingVisitEventProcessor]
 *   - To move events from [UnresolvedPendingVisitEvent] to [ResolvedPendingVisitEvent] state.
 * - [ResolvedPendingVisitEventProcessor] and its [SequencedResolvedPendingVisitEventProcessor] impl.
 *   - This is the heart of the logic where we figure out
 *    - How to apply auto unfocus.
 *    - How to filter out events that are less than min visitation time.
 * - [VisitHistoryPersistenceLayer]
 *   - To persist the events to disk and read them back in.
 * */
@AnchorPoint("anchor_point.pO3p8crvnJVuRv8p4c4LfIhq.E")
class VisitHistoryServiceImpl(
  val coroutineScope: CoroutineScope,
  val visitHistoryFileLocator: VisitHistoryFileLocator,
  val visitationHistoryConfig: VisitationHistoryConfig,
  val unresolvedPendingVisitEventProcessor: UnresolvedPendingVisitEventProcessor,
  val writeEventsChannel: VisitWriteChannel,
  val resolvedScheduler: ResolvedPendingVisitEventProcessor,
  outFactory: OutFactory,
  timeProvider: TimeProvider,
  private val noteIdIndex: NoteIdIndex,
  eventEmitter: EventEmitter,
) : VisitHistoryService {
  private val lastVisitPairsCache = LastVisitPairsCache()
  private val persistence: VisitHistoryPersistenceLayer =
    VisitHistoryPersistenceLayer.create(
      visitHistoryFileLocator,
      outFactory,
      noteIdIndex,
      eventEmitter,
      lastVisitPairsCache,
    )

  val out = outFactory.getOutForClass(VisitHistoryServiceImpl::class)

  override suspend fun enqueueUnresolvedEvent(unresolvedPendingVisitEvent: UnresolvedPendingVisitEvent) {
    this.unresolvedPendingVisitEventProcessor.enqueue(unresolvedPendingVisitEvent)
  }

  init {
    // This class starts channel reading and persisting of events upon initialization
    // on new co-routine, we do not need to keep a reference to it
    VisitHistoryChannelPersister.initAndStartChannelConsumption(
      coroutineScope,
      outFactory,
      writeEventsChannel,
      timeProvider,
      persistence,
    )
  }

  override suspend fun getAllVisitEventsForUser(vaults: List<Vault>): VisitPairsBundle = persistence.getAllVisitEventsForUser(vaults)

  override val haveAllVisitEventsBeenAttemptedToReadIn: Boolean
    get() = persistence.haveAllVisitEventsBeenAttemptedToReadIn

  override suspend fun getVisitPairFromCache(noteId: NoteId): VisitPair? = this.lastVisitPairsCache.get(noteId)

  override suspend fun readInLastVisitPairsForUserDuringInit(vaults: List<Vault>): Map<NoteId, VisitPair> =
    persistence.readInLastVisitPairsForUserDuringInit(vaults)

  override suspend fun enableConsumption() {
    this.unresolvedPendingVisitEventProcessor.enableConsumption()
  }

  override fun getConfig(): VisitationHistoryConfig = this.visitationHistoryConfig

  override suspend fun getNoteInFocus(timeout: Duration): FocusedNoteId? {
    // To get the note in focus, we first need to make sure any of the unresolved events
    // have been processed. So that if there were brand-new notes that were created
    // we would account for them and not give stale data.
    unresolvedPendingVisitEventProcessor.await(timeout)

    return resolvedScheduler.getFocusedNoteId()
  }

  override suspend fun awaitUnfocusWriteCompletion(timeout: Duration) {
    val elapsed = measureTime { unresolvedPendingVisitEventProcessor.await(timeout) }

    resolvedScheduler.awaitUnfocusWriteCompletion(timeout - elapsed)
  }

  override suspend fun dropFocusIfInVault(vaultDirectory: Directory) {
    // Await any pending unresolved events to be processed
    unresolvedPendingVisitEventProcessor.await(5.seconds)

    // Check if the currently focused note belongs to this vault
    val focusedNoteId = resolvedScheduler.getFocusedNoteId() ?: return
    val focusedNote = noteIdIndex.getById(focusedNoteId.value) ?: return

    if (focusedNote.vault.directory.path.absoluteNormalizedPathStr != vaultDirectory.path.absoluteNormalizedPathStr) {
      return // Focused note is not in this vault, nothing to do
    }

    // Drop the focus
    resolvedScheduler.dropEventsForNoteId(focusedNoteId.value)

    out.debug("dropped_focus_for_vault_deregistration") {
      listOf(
        Val(vaultDirectory, ValType.DIRECTORY),
        Val(focusedNoteId.value, ValType.NOTE_ID),
      )
    }
  }

  override suspend fun close() {
    // First close the unresolved processor, so that it can finish pushing any
    // remaining events to the resolved processor
    this.unresolvedPendingVisitEventProcessor.close()

    // Then we can close the resolved processor, it will perform any of the unfocusing
    // that is required if the open visitation windows meet the criteria.
    this.resolvedScheduler.close()
  }
}
