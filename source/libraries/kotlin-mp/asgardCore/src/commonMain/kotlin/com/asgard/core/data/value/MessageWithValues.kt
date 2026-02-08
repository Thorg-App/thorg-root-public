package com.asgard.core.data.value

import kotlin.collections.toList

/**
 * Message that is allowed to contain a list of [[Val]] so that the sensitivity of
 * data values is not lost in a string. */
data class MessageWithValues(
  val message: String,
  val values: List<Val>,
) {
  constructor(message: String, vararg values: Val) : this(message, values.toList())
}
