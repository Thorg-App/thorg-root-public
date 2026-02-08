package com.thorg.core.orchestration.config

import kotlinx.serialization.Serializable

@Serializable
data class TimeoutConfig(
  val markdownParseTimeout: MarkdownParseTimeout = MarkdownParseTimeout(),
) {
  @Serializable
  data class MarkdownParseTimeout(
    /**
     * Related note (not ready/meant for external doc):
     * [Markdown parsing Benchmark Parallization](thorg://notes/kj5up9m730ho9u0lneduq0u) */
    val minTimeoutForParseMillis: Int = 2000,
  )
}
