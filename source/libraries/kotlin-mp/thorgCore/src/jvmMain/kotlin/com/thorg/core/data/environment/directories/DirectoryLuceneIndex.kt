package com.thorg.core.data.environment.directories

import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.DirectoryImpl

/**
 *  Class which represents LUCENE INDEX DIRECTORY.
 *
 *  Added for type safety and easier navigation.*/
class DirectoryLuceneIndex(
  filePath: FilePath,
) : DirectoryImpl(filePath) {
  constructor(directory: Directory) : this(directory.path)
}
