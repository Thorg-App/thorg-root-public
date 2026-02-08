package com.asgard.core.file

expect fun getNormalizedPath(path: String): String

expect fun getAbsoluteNormalizedPath(path: String): String

/**
 * Checks if the given path string represents a filesystem root.
 * - On Unix/Linux/macOS: "/" is root
 * - On Windows: Drive roots like "C:\" are roots
 */
expect fun isRootPath(path: String): Boolean
