package com.thorg.testsetup.chaos

import com.asgard.core.threading.collections.MutableSynchronizedMap
import com.thorg.core.data.core.NoteId
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPointWithNoteId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration

class BlockOnCertainNoteIdsSnail : ChaosSnail {
  private val map:
    MutableSynchronizedMap<
      InteractionPointWithNoteId,
      MutableSynchronizedMap<NoteId, CompletableDeferred<Unit>>,
    > =
    MutableSynchronizedMap()

  override suspend fun touchSnail(
    interactionPoint: ChaosSnail.InteractionPoint,
    timeout: Duration,
  ) {
    // No-op
  }

  override suspend fun touchSnailWithNoteId(
    interactionPoint: InteractionPointWithNoteId,
    noteId: String,
    timeout: Duration,
  ) {
    withTimeout(
      timeout,
    ) {
      val innerMap = map.get(interactionPoint)

      if (innerMap != null) {
        val completable = innerMap.get(noteId)

        if (completable != null && !completable.isCompleted) {
          completable.await()
        }
      }
    }
  }

  suspend fun blockOn(
    interactionPoint: InteractionPointWithNoteId,
    noteId: NoteId,
  ) {
    val innerMap = map.getOrPut(interactionPoint, { MutableSynchronizedMap() })

    innerMap.put(noteId, CompletableDeferred())
  }

  override suspend fun releaseAllInteractionPoints() {
    map.clear()
  }

  suspend fun release(
    interactionPoint: InteractionPointWithNoteId,
    id: NoteId,
  ) {
    map.get(interactionPoint)!!.get(id)!!.complete(Unit)
  }
}
