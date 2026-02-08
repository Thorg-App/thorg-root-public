package com.thorg.core.testing.chaos

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Chaos snail (naming based on [Chaos Monkey](https://netflix.github.io/chaosmonkey/))
 *
 * Responsible for exposing hooks for making edge case testing easier.
 *
 * The primary use case is allowing to add delays/blockage of particular execution.
 *
 * We will start out with real implementation only living in test code package.
 * If we want to move the real implementation out of test code package then
 * look at [dev_only](thorg://notes/ev3z4v8v2rcy9geqbx0ke68).
 *
 * @             _________
 *  \____       /         \
 *  /    \     /   ____    \
 *  \_    \   /   /    \    \
 *    \    \ (    \__/  )    )
 *     \    \_\ \______/    /
 *      \      \           /___
 *       \______\_________/____"-_⠀
 * */
interface ChaosSnail {
  /**
   * In production/release build this will be a NO-OP, while during tests we can
   * inject desired functionality at points defined in [InteractionPoint] */
  suspend fun touchSnail(
    interactionPoint: InteractionPoint,
    timeout: Duration = 10.seconds,
  )

  suspend fun touchSnailWithNoteId(
    interactionPoint: InteractionPointWithNoteId,
    noteId: String,
    timeout: Duration = 10.seconds,
  )

  suspend fun releaseAllInteractionPoints()

  companion object {
    /**
     * Harmless prod ready snail that will NOT meaningfully slow anything down.
     *
     * (will be a negligible no-op function call, when snail methods are called) */
    fun standardNoOpSnail(): ChaosSnail = NoOpChaosSnail()

    val SNAIL_EMOJI = "\uD83D\uDC0C"
  }

  /** Represents from where chaos snail is called.
   *
   *  Do not use enum values from this enum values in more than one place in
   *  production code. To keep it clear where the snail interaction points
   *  are called. */
  enum class InteractionPoint {
    InInitializationAfterSearchIndexReadyBeforeDirectoriesMonitored,
    SNAIL_SELF_TEST_CALL_1,
    SNAIL_SELF_TEST_CALL_2,
    BackgroundFileChangeProcessorCoroutineInLoopPreSingleRun,
  }

  enum class InteractionPointWithNoteId {
    MARKDOWN_UNRESOLVED_PROCESSING_PRE_UNRESOLVED_LINK_GET,
    MARKDOWN_UNRESOLVED_PROCESSING_POST_UNRESOLVED_LINK_GET,
    MARKDOWN_RESOLUTION_PRE_CLEAR_PREVIOUS_LINKS,
    MARKDOWN_RESOLUTION_POST_CLEAR_PREVIOUS_LINKS,
  }
}

private class NoOpChaosSnail : ChaosSnail {
  override suspend fun touchSnail(
    interactionPoint: ChaosSnail.InteractionPoint,
    timeout: Duration,
  ) {
    // No-op
  }

  override suspend fun touchSnailWithNoteId(
    interactionPoint: ChaosSnail.InteractionPointWithNoteId,
    noteId: String,
    timeout: Duration,
  ) {
  }

  override suspend fun releaseAllInteractionPoints() {
    // No-op
  }
}

/** we can only know who is most aggressive if at least one is NO-OP snail. */
fun ChaosSnail.Companion.chooseMostAggressive(
  snail1: ChaosSnail,
  snail2: ChaosSnail,
): ChaosSnail {
  if (snail1 !is NoOpChaosSnail && snail2 !is NoOpChaosSnail) {
    throw IllegalArgumentException("At least one of the snails must be No-Op snail")
  }

  if (snail1 !is NoOpChaosSnail) {
    return snail1
  }

  if (snail2 !is NoOpChaosSnail) {
    return snail2
  }

  require(snail1 is NoOpChaosSnail)
  return snail1
}
