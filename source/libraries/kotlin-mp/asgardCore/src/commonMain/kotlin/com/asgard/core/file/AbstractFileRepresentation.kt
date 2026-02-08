package com.asgard.core.file

/**
 * This class is responsible for resolving equality checks for objects which represent a
 * physical file location, such that two different objects which represent the same file location are
 * considered equal. See [File Path Equality](thorg://notes/wkpufco881udmx66ixyhtd1/)
 *
 * Equality checks support `..` and `.` normalization. For example, the following paths are all considered
 * equal:
 * - /tmp/foo
 * - /tmp/foo/
 * - /tmp/./foo
 * - /tmp/foo/../foo
 *
 * However, no checks are made across operating system notation differences. For example, the following paths
 * are NOT considered equal:
 * - /tmp/foo
 * - \tmp\foo
 * - C:\tmp\foo
 */
abstract class AbstractFileRepresentation {
  abstract val rawPathStr: String

  val absoluteNormalizedPathStr: String by lazy {
    getAbsoluteNormalizedPath(rawPathStr)
  }

  val relativeNormalizedPathStr: String by lazy {
    getNormalizedPath(rawPathStr)
  }

  override fun hashCode(): Int = absoluteNormalizedPathStr.hashCode()

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other == null || this::class != other::class) return false
    other as AbstractFileRepresentation
    return absoluteNormalizedPathStr == other.absoluteNormalizedPathStr
  }
}
