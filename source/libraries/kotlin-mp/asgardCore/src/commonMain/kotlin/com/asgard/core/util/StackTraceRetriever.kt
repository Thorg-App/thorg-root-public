package com.asgard.core.util

/**
 * Represents a filtered stack trace element.
 */
data class StackTraceElementInfo(
  val className: String,
  val methodName: String,
  val fileName: String?,
  val lineNumber: Int,
)

/**
 * Interface for retrieving stack trace elements.
 *
 * [Get Stack Trace of Methods That Called Us](http://www.glassthought.com/notes/89l1oktzwemo90ezb7scuvd)
 */
interface StackTraceRetriever {
  /**
   * Returns the filtered stack trace starting from the first relevant caller.
   *
   * [Get Stack Trace of Methods That Called Us](http://www.glassthought.com/notes/89l1oktzwemo90ezb7scuvd)
   *
   */
  fun getStackTrace(): List<StackTraceElementInfo>
}

/**
 * Expect declaration for platform-specific implementation.
 */
expect fun getStackTraceRetriever(): StackTraceRetriever
