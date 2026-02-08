package com.asgard.core.file

/** File within directory.
 *
 * Use case: When we want to refer to a file within a directory.
 *
 * Mainly motivated when working with GIT to introduce this abstraction instead
 * of using raw relative path strings. Especially to avoid confusion of
 * whether the strings are file paths or +/- changes. In such cases we don't
 * want to use just the File abstraction since that looses the relative path.
 * */
data class DirectoryFile(
  val directory: Directory,
  /** Path that is relative to the directory */
  val relativePath: String,
) {
  fun asFile(): File = directory.resolve(relativePath)
}
