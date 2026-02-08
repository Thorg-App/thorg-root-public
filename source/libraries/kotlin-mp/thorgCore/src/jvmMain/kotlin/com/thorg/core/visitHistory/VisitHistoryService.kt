package com.thorg.core.visitHistory

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.lifecycle.AsgardCloseable
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.Vault
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitPairsBundle
import com.thorg.core.visitHistory.data.VisitPair
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

interface VisitHistoryCacheReader {
  /** Answers whether the visitation events have been attempted to be read in.
   *
   *  It will return TRUE after an attempt has been made and completed whether
   *  it completed by SUCCESS or FAILURE (as right now we want to keep going
   *  even if visitation read in fails).
   *  */
  val haveAllVisitEventsBeenAttemptedToReadIn: Boolean

  suspend fun getVisitPairFromCache(noteId: NoteId): VisitPair?
}

/**
 * [VisitHistoryService](thorg://notes/cs5tulj0k79ea1j9uoa5jzl)
 *
 * Tracks note focus state and visit history. At most ONE note can be in focus at any time.
 * Focus is established via FOCUS events and cleared via UNFOCUS events.
 */
@AnchorPoint("anchor_point.JXZVHvb6ptAeSv9MFnaFfSu9.E")
interface VisitHistoryService :
  VisitHistoryCacheReader,
  AsgardCloseable {
  /**
   * Gets the current note in focus, or null if no note is focused.
   *
   * At most ONE note can be in focus at any time.
   *
   * Why suspend: because calling this method could result in awaiting of
   * unresolved channel processing.
   */
  suspend fun getNoteInFocus(timeout: Duration): FocusedNoteId?

  /**
   * Waits for pending UNFOCUS writes completion.
   *
   * This will wait for UNFOCUS events to be fully processed and written.
   */
  suspend fun awaitUnfocusWriteCompletion(timeout: Duration = 5.seconds)

  /**
   * See [com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent] for more info.
   *
   * This will get enqueued to be resolved and later processed per
   * [Algorithm Min Visitation Time and Auto Unfocus](thorg://notes/yncuxqw39xsh1f7dh0t7tag)
   * */
  suspend fun enqueueUnresolvedEvent(unresolvedPendingVisitEvent: UnresolvedPendingVisitEvent)

  suspend fun getAllVisitEventsForUser(vaults: List<Vault>): VisitPairsBundle

  suspend fun readInLastVisitPairsForUserDuringInit(vaults: List<Vault>): Map<NoteId, VisitPair>

  suspend fun enableConsumption()

  fun getConfig(): VisitationHistoryConfig

  /**
   * Drops focus if the currently focused note belongs to the specified vault.
   *
   * Since at most ONE note can be in focus at any time, this simply checks
   * if that note belongs to the vault and clears it if so.
   *
   * MUST be called BEFORE deregistering a vault to prevent UNFOCUS errors
   * for notes that will be de-indexed.
   */
  suspend fun dropFocusIfInVault(vaultDirectory: Directory)
}
