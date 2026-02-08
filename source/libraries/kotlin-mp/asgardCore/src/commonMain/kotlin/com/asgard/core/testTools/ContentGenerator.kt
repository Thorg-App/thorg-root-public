package com.asgard.core.testTools

class ContentGenerator {
  companion object {
    fun generateRandomString(length: Int): String {
      require(length > 0) { "Length must be a positive integer." }

      val characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
      return (1..length)
        .map { characters.random() }
        .joinToString("")
    }
  }
}
