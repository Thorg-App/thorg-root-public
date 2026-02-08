package com.thorg.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.NonRetryableException

class NoteIdGenerationFailureException(
  messageWithValues: MessageWithValues,
) : NonRetryableException(messageWithValues)
