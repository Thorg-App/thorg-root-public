package com.asgard.core.file

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.env
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** [Directory](thorg://notes/74ck86j0z911v6nkp1dmkvl) */
@AnchorPoint("anchor_point.SidSyxuVG6rRgHTJqSGj3Tyo")
interface Directory {
  /** Is it a hidden directory (starts with .) */
  val isHidden: Boolean

  /** Same as path.name */
  val name: String
  val absoluteNormalizedPathStr: String
  val path: FilePath

  fun resolve(pathWithinDirectory: String): File

  fun resolve(pathWithinDirectory: FilePath): File = resolve(pathWithinDirectory.relativeNormalizedPathStr)

  /**
   * Resolve a subdirectory within this instance of directory.
   *
   *  @param pathWithinDirectory relative path within this directory. */
  fun resolveDirectory(pathWithinDirectory: String): Directory

  fun exists(): Boolean

  /**
   * Copies contents of the current directory recursively to
   * destination directory that is expected to note exist yet. */
  fun copyRecursivelyTo(destinationDir: Directory)

  fun toFile(): File

  /**
   * Verifies that the directory exists. Throws exception if it does not exist.
   *
   * @return 'this' instance to be able to chain the method further. */
  fun verifyExists(): Directory

  /**
   *  Verifies that the directory does not exist. Throw exception if dir exists.
   *
   *  @return 'this' instance to be able to chain the method further. */
  fun verifyDoesNotExist(): Directory

  fun verifyEmptyOrDoesNotExist(msg: String): Directory

  /** Create the path of directories leading up to this directory
   *  if they do not exist and create this directory as well, if it
   *  does not exist.
   *
   * @return 'this' instance to be able to chain the method further. */
  fun mkdirs(): Directory

  /** Deletes recursively and returns reference to this (to directory that no longer exists) */
  fun deleteRecursively(): Directory

  /**
   * Lists files within the directory (not recursively).
   *
   * This list will include child directories (not nested directories).
   *
   * * */
  fun listFiles(): List<File>

  /** Lists all children and descendent files (without following symlinks)
   *
   *  This is potentially a long operation. Hence, be careful.
   *  It also caches the found files in memory to return as a single list,
   *  Hence again be careful.
   *
   *  Also note: this implementation purposely does NOT follow symbolic links.
   *  To prevent issues around circular directories.*/
  fun listFilesRecursively(shouldIncludeHidden: Boolean = true): List<File>

  /**
   * Throws if there is an overwrite clash prior to doing any copying
   * (Hidden files like .git do not count as clashes). Hidden files are
   * not copied by this method. Creates destination directory if it does not exist.
   * */
  fun copyNonHiddenContentsTo(to: Directory): Directory

  companion object {
    val home: Directory by lazy { directory(System.getProperty("user.home")) }
    val workingDir: Directory by lazy { directory(System.getProperty("user.dir")) }

    fun home(): Directory = home

    fun workingDir(): Directory = workingDir
  }
}
