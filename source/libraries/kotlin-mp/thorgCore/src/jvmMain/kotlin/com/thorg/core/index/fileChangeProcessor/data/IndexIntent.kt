package com.thorg.core.index.fileChangeProcessor.data

import kotlinx.serialization.Serializable

/** Represents the intended index operation for a file. */
@Serializable
enum class IndexIntent {
  /** File should be added to or updated in the index. */
  TO_INDEX,

  /** File should be removed from the index. */
  TO_DEINDEX,
}
