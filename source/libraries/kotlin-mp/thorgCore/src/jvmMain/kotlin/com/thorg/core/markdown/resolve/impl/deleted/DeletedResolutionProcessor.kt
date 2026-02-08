package com.thorg.core.markdown.resolve.impl.deleted

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.verification.SingleThreadVerifier
import com.thorg.core.data.core.Note
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.markdown.resolve.impl.SingleNoteResolutionProcessor
import com.thorg.core.markdown.resolve.impl.deleted.impl.ComingOutOfRemovedProcessing
import com.thorg.core.markdown.resolve.impl.deleted.impl.GoingIntoRemovedProcessing

/** [Deleted Resolution Flow](thorg://notes/11fiq004v4csd9ntlnui0o8) */
@AnchorPoint("anchor_point.RyUoYhltcrxcfTwfbfSOmRww")
class DeletedResolutionProcessor(
  linkIndexBundle: LinkIndexBundle,
  outFactory: OutFactory,
) {
  /**
   * Update of the indexes should happen on a single thread see [SingleNoteResolutionProcessor].
   * However, there appeared to be something indicative of a race condition, when
   * it came to deletion (when we had deletion of one-to-many scenario). Hence,
   * for sanity check added single thread verifier here.*/
  private val singleThreadVerifier =
    SingleThreadVerifier.standard(
      outFactory = outFactory,
      classHoldingVerifier = DeletedResolutionProcessor::class,
    )

  private val comingOutOfRemovedProcessing: ComingOutOfRemovedProcessing =
    ComingOutOfRemovedProcessing(
      linkIndexBundle,
    )

  private val goingIntoRemovedProcessing: GoingIntoRemovedProcessing =
    GoingIntoRemovedProcessing(
      linkIndexBundle,
    )

  suspend fun processDeleted(deletedNote: Note) {
    try {
      singleThreadVerifier.entry()

      comingOutOfRemovedProcessing.process(deletedNote)
      goingIntoRemovedProcessing.process(deletedNote)
    } finally {
      singleThreadVerifier.exit()
    }
  }
}

/** Here to navigation refer to [DeletedResolutionProcessor] */
private class RemovedResolutionProcessor
