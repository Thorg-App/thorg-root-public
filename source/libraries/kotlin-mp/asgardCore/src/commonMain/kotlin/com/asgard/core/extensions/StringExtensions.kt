package com.asgard.core.extensions

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardVerifyException

/** Regex to match line separators: both Unix (\n) and Windows (\r\n). */
private val LINE_SEPARATOR_REGEX = Regex("\\r?\\n")

fun String.splitLines(): List<String> = this.split(LINE_SEPARATOR_REGEX)

fun String.isAlphanumericAllowUnderscoreDash(): Boolean = this.isNotEmpty() && this.matches(Regex("^[a-zA-Z0-9_-]*$"))

fun String.isLowerCase(): Boolean = this.isNotEmpty() && this == this.lowercase()

fun String.containsNewLine(): Boolean = this.contains("\n")

/**
 * @param expected what is it expected to equal to.
 * @param why why is expected to equal*/
fun String.verifyEquals(
  expected: String,
  why: String,
) {
  if (this != expected) {
    throw AsgardVerifyException(
      MessageWithValues(
        "String did not equal the expected string. Why was it expected to equal=[$why]",
        Val(expected, ValType.EXPECTED_STRING),
        Val(this, ValType.ACTUAL_STRING),
      ),
    )
  }
}
