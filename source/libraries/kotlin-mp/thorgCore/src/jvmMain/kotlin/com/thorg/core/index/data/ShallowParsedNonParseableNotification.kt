package com.thorg.core.index.data

import com.thorg.core.index.fileChangeProcessor.data.StagedEntry

data class ShallowParsedNonParseableNotification(
  val stagedEntry: StagedEntry,
)
