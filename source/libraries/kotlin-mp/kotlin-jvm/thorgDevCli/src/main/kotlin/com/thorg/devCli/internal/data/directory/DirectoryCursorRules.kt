package com.thorg.devCli.internal.data.directory

import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.DirectoryImpl

/**
 * Directory which holds cursor rules.
 * */
class DirectoryCursorRules(
  filePath: FilePath,
) : DirectoryImpl(filePath) {
  constructor(directory: Directory) : this(directory.path)
}
