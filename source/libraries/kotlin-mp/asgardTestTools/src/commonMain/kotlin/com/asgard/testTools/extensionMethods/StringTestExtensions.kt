package com.asgard.testTools.extensionMethods

/**
 * Normalizes line endings to LF for cross-platform test consistency.
 */
fun String.normalizeLineEndings(): String = replace("\r\n", "\n").replace("\r", "\n")
