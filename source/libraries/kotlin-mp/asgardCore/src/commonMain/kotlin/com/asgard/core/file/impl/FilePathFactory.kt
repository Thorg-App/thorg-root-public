package com.asgard.core.file.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath

expect fun filePath(vararg path: String): FilePath

expect fun filePathAllowsRelativeTo(
  directory: Directory,
  vararg path: String,
): FilePath
