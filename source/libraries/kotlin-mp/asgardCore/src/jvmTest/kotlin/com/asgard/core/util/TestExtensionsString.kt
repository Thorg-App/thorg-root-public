package com.asgard.core.util

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper

// Custom exception for invalid JSON
class InvalidJsonException(
  message: String,
) : RuntimeException(message)

private val objectMapper = ObjectMapper()

// Extension function to validate JSON string and throw if invalid
fun String.shouldBeValidJson() {
  try {
    objectMapper.readTree(this)
  } catch (e: JsonProcessingException) {
    throw InvalidJsonException("Invalid JSON: ${e.message}")
  }
}
