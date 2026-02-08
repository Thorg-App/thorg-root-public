package com.asgard.core.file.impl

import com.asgard.core.file.*

expect open class DirectoryImpl(
  rawPathStr: String,
) : AbstractDirectory {
  constructor(path: FilePath)
  constructor(file: File)

  override fun resolve(pathWithinDirectory: String): File

  override fun resolveDirectory(pathWithinDirectory: String): Directory

  override fun exists(): Boolean

  override fun copyRecursivelyTo(destinationDir: Directory)

  override fun mkdirs(): Directory

  override fun deleteRecursively(): Directory

  override fun listFiles(): List<File>

  override fun listFilesRecursively(shouldIncludeHidden: Boolean): List<File>

  override fun copyNonHiddenContentsTo(to: Directory): Directory
}
