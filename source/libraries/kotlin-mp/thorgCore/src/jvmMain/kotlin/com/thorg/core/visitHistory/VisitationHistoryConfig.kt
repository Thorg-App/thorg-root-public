package com.thorg.core.visitHistory

/** Configuration access for visitation history. */
interface VisitationHistoryConfig {
  /**
   * Minimum time for user to spend in the note to deem it as a visit.
   *
   * [Min Visitation Time](thorg://notes/uuopjd9qtf8raq8b6dreoll)*/
  fun minVisitationMillis(): Long

  /**
   * TTL for auto-unfocus due to idle.
   * After this duration without activity, a focused note will be automatically unfocused.
   *
   * [Auto Unfocus](thorg://notes/mxo8g632keryd5uutlxr87b)
   */
  fun autoUnfocusTtlMillis(): Long

  fun inCloseVicinityMillis(): Long

  fun maxExpectedSizeOfVisitSequenceBuffer(): Int
}
