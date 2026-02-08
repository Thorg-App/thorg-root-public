package com.thorg.core.markdown.util

object SimpleTruncationUtil {
  fun truncateSimple(
    input: String,
    maxAllowSize: Int,
  ): SimpleTruncationResult {
    if (input.length > maxAllowSize) {
      return SimpleTruncationResult(
        text = input.take(maxAllowSize) + "...",
        wasTruncated = true,
      )
    } else {
      // No truncation needed, return the full markdown
      return SimpleTruncationResult(
        text = input,
        wasTruncated = false,
      )
    }
  }
}

data class SimpleTruncationResult(
  val text: String,
  val wasTruncated: Boolean,
)
