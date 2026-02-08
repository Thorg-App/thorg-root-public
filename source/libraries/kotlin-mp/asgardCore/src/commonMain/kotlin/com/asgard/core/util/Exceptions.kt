package com.asgard.core.util

expect fun getStackTraceAsString(throwable: Throwable): String

/**
 * Formats only THIS exception's stack trace frames.
 * Returns ONLY stack frames, each on its own line, prefixed with "\tat ".
 * Does NOT include exception class name or message (those are in separate fields).
 * Does NOT include "Caused by:" sections.
 *
 * Example output:
 * ```
 * \tat com.example.MyClass.myMethod(MyClass.kt:42)
 * \tat com.example.Caller.call(Caller.kt:10)
 * ```
 */
expect fun formatStackTraceFramesOnly(throwable: Throwable): String

/**
 * Formats stack trace frames with deduplication against a parent throwable.
 * Removes the common suffix (frames shared between this throwable and parent).
 * This mimics Java's "... X more" behavior but instead omits the duplicated frames entirely.
 *
 * @param throwable The exception to format
 * @param parentThrowable The parent exception whose frames should be deduplicated (nullable)
 * @return Stack trace with only unique frames (not present in parent)
 */
expect fun formatStackTraceFramesDeduped(
  throwable: Throwable,
  parentThrowable: Throwable?,
): String
