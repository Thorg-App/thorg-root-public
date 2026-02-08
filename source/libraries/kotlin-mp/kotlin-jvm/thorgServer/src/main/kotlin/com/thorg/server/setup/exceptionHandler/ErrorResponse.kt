package com.thorg.server.setup.exceptionHandler

import com.asgard.core.data.userMessage.UserMessage

data class ErrorResponse(
  val message: String,
  val exception: String,
  val requestAsString: String,
  val userMessage: UserMessage? = null,
)
