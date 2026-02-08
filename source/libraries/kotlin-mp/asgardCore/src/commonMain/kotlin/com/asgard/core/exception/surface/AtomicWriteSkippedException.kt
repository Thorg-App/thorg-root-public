package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues

class AtomicWriteSkippedException(
  val skipReason: SkipReason,
  val mwv: MessageWithValues,
) : AsgardFileException(mwv) {
  enum class SkipReason {
    DESTINATION_FILE_DELETED,
    CHANGE_DETECTED_DURING_REVISION
  }
}

