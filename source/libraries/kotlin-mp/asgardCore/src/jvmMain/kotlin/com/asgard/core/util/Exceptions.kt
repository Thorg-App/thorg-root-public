package com.asgard.core.util

import com.google.common.base.Throwables

actual fun getStackTraceAsString(throwable: Throwable): String {
  // I wrote this cascade then asked Claude to review.
  //
  // Part of Claude's Review:
  // Appropriate paranoia for error handling context: When you're already in an
  // error state and trying to get diagnostic information, the last thing you
  // want is another exception. This defensive approach is justified.

  return try {
    Throwables.getStackTraceAsString(throwable)
  } catch (e: Exception) {
    try {
      "Failed to get stack trace of throwable.toString=[$throwable]"
    } catch (e: Exception) {
      try {
        "Failed to get stack trace and toString() of throwable with message: [${e.message}]"
      } catch (e: Exception) {
        // If simple name fails I presume JVM is corrupted at which point we might as well give up
        val simpleName = throwable::class.simpleName
        "Failed to get stack trace, and toString, and e.message of exception of class: [$simpleName]"
      }
    }
  }
}

actual fun formatStackTraceFramesOnly(throwable: Throwable): String =
  formatSafely {
    throwable.stackTrace.toFramesString()
  }

actual fun formatStackTraceFramesDeduped(
  throwable: Throwable,
  parentThrowable: Throwable?,
): String =
  formatSafely {
    val stackTrace = throwable.stackTrace
    val parentStackTrace = parentThrowable?.stackTrace

    if (parentStackTrace.isNullOrEmpty()) {
      return@formatSafely stackTrace.toFramesString()
    }

    // Find common suffix by reversing and finding common prefix
    val commonSuffixLength =
      stackTrace
        .reversed()
        .zip(parentStackTrace.reversed())
        .takeWhile { (a, b) -> a.isSameFrame(b) }
        .count()

    stackTrace.dropLast(commonSuffixLength).toFramesString()
  }

private inline fun formatSafely(block: () -> String): String =
  try {
    block()
  } catch (e: Exception) {
    try {
      "[Failed to format stack trace: ${e.message}]"
    } catch (_: Exception) {
      "[Failed to format stack trace]"
    }
  }

private fun Array<StackTraceElement>.toFramesString(): String = joinToString(separator = "\n") { it.toFrameString() }

private fun List<StackTraceElement>.toFramesString(): String = joinToString(separator = "\n") { it.toFrameString() }

private fun StackTraceElement.isSameFrame(other: StackTraceElement): Boolean =
  className == other.className &&
    methodName == other.methodName &&
    fileName == other.fileName &&
    lineNumber == other.lineNumber

private fun StackTraceElement.toFrameString(): String = "\tat $className.$methodName(${fileName ?: ""}:$lineNumber)"
