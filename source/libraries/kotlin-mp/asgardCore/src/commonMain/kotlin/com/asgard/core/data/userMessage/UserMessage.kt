package com.asgard.core.data.userMessage

import com.asgard.core.data.value.Val

/** Class to contain data destined to be shown to the user. */
data class UserMessage(
  val message: String,
  val values: List<Val>,
)
