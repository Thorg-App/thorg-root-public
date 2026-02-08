package com.thorg.testsetup.chaos

import com.asgard.core.out.OutFactory
import com.asgard.core.threading.coordination.SyncFlags
import com.thorg.core.testing.chaos.ChaosSnail
import io.kotest.common.runBlocking
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * This [ChaosSnail] implementation blocks registered [ChaosSnail.InteractionPoint]s
 * when they are touched ([ChaosSnail.touchSnail]), until the interaction point
 * is explicitly released.
 * */
class BlockUntilReleasedSnail private constructor(
  private val syncFlags: SyncFlags,
) : ChaosSnail {
  companion object {
    val LOGGING_INTERVAL = 1.seconds

    fun standard(
      whichInteractionsToBlock: List<ChaosSnail.InteractionPoint>,
      outFactory: OutFactory,
    ): BlockUntilReleasedSnail =
      runBlocking {
        val syncFlags =
          SyncFlags(
            outFactory,
            loggingMessagePrefix = "[${ChaosSnail.SNAIL_EMOJI}][CHAOS_SNAIL]",
          )

        whichInteractionsToBlock.forEach {
          syncFlags.registerIncompleteFlag(it.name)
        }

        BlockUntilReleasedSnail(syncFlags)
      }
  }

  override suspend fun touchSnail(
    interactionPoint: ChaosSnail.InteractionPoint,
    timeout: Duration,
  ) {
    val flagName = interactionPoint.name

    if (syncFlags.isFlagRegistered(flagName)) {
      syncFlags.waitForFlagsWithTimeout(listOf(flagName), timeout, LOGGING_INTERVAL)
    }
  }

  override suspend fun touchSnailWithNoteId(
    interactionPoint: ChaosSnail.InteractionPointWithNoteId,
    noteId: String,
    timeout: Duration,
  ) {
    // Allow the flow to as NO-OP.
    // Not implemented for note id only regular interaction for this snail.
  }

  override suspend fun releaseAllInteractionPoints() {
    syncFlags.getAllFlags().forEach {
      syncFlags.completeFlag(it)
    }
  }

  suspend fun releaseInteractionPoint(interactionPoint: ChaosSnail.InteractionPoint) {
    syncFlags.completeFlag(interactionPoint.name)
  }
}
