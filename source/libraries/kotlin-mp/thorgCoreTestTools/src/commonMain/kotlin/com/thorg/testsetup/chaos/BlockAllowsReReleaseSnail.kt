package com.thorg.testsetup.chaos

import com.asgard.core.threading.collections.MutableSynchronizedMap
import com.asgard.core.threading.coordination.CountingLatch
import com.thorg.core.testing.chaos.ChaosSnail
import kotlin.time.Duration

class BlockAllowsReReleaseSnail : ChaosSnail {
  private val map = MutableSynchronizedMap<ChaosSnail.InteractionPoint, CountingLatch>()

  override suspend fun touchSnail(
    interactionPoint: ChaosSnail.InteractionPoint,
    timeout: Duration,
  ) {
    if (map.containsKey(interactionPoint)) {
      map.get(interactionPoint)!!.await(timeout)
    }
  }

  suspend fun block(interactionPoint: ChaosSnail.InteractionPoint) {
    val latch =
      map.getOrPut(
        interactionPoint,
        {
          CountingLatch()
        },
      )

    latch.setCount(1)
  }

  suspend fun unblock(interactionPoint: ChaosSnail.InteractionPoint) {
    map.get(interactionPoint)?.setCount(0)
  }

  override suspend fun touchSnailWithNoteId(
    interactionPoint: ChaosSnail.InteractionPointWithNoteId,
    noteId: String,
    timeout: Duration,
  ) {
    // NO op.
  }

  override suspend fun releaseAllInteractionPoints() {
    map.values().forEach {
      it.setCount(0)
    }
  }
}
