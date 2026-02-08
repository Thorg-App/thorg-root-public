package com.thorg.core.visitHistory.impl

import com.thorg.core.Constants
import com.thorg.core.visitHistory.VisitationHistoryConfig
import kotlin.time.Duration

class VisitationHistoryConfigImpl(
  var minVisitationMillis: Long,
  var autoUnfocusTtlMillis: Long,
  /**
   * [In Close Vicinity](thorg://notes/2lzhwkj35xslcrs25ndbefb)
   * */
  var inCloseVicinityMillis: Long = Constants.VisitHistory.CLOSE_VICINITY_MILLIS,
  var maxExpectedSizeOfVisitSequenceBuffer: Int =
    Constants.VisitHistory.MAX_SIZE_OF_IN_MEMORY_VISIT_HISTORY_BUFFER,
) : VisitationHistoryConfig {
  override fun minVisitationMillis(): Long = minVisitationMillis

  override fun autoUnfocusTtlMillis(): Long = autoUnfocusTtlMillis

  override fun inCloseVicinityMillis(): Long = inCloseVicinityMillis

  override fun maxExpectedSizeOfVisitSequenceBuffer(): Int = maxExpectedSizeOfVisitSequenceBuffer

  fun withMinVisitHistoryThreshold(duration: Duration): VisitationHistoryConfigImpl {
    this.minVisitationMillis = duration.inWholeMilliseconds

    return this
  }

  fun withInCloseVicinityThreshold(duration: Duration): VisitationHistoryConfigImpl {
    this.inCloseVicinityMillis = duration.inWholeMilliseconds

    return this
  }

  fun withAutoFocusTTLThreshold(duration: Duration): VisitationHistoryConfigImpl {
    this.autoUnfocusTtlMillis = duration.inWholeMilliseconds

    return this
  }

  fun withMaxInSequenceBuffer(size: Int): VisitationHistoryConfigImpl {
    this.maxExpectedSizeOfVisitSequenceBuffer = size

    return this
  }

  companion object
}
