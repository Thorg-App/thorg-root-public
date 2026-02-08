package com.asgard.core.file.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath

actual fun filePath(vararg path: String): FilePath = FilePathFactory.createPath(*path)

actual fun filePathAllowsRelativeTo(
  directory: Directory,
  vararg path: String,
): FilePath = FilePathFactory.createPathRelativeToDir(directory, *path)
