package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.annotation.DontCache
import com.thorg.core.orchestration.config.ThorgConfig
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Refer to [[ThorgConfig]] for proper usage of config object.
 *
 * Refer to [FileChangeEventListener](thorg://notes/s3g5ywpjjmvogvv2j8k7pe8) for documentation
 * on related implementation. */
@Serializable
@DontCache
data class FileChangeProcessorConfig(
  /**
   * Minimum time to delay between flushes of [[FileChangeStagingArea]].
   *
   * This delay is added to
   * 1. Allow batching of file change events.
   * 2. Allow deduplication of events to happen during batching wait.
   *  */
  val minTimeToPassBetweenFlushes: Duration = 15.milliseconds,
)
