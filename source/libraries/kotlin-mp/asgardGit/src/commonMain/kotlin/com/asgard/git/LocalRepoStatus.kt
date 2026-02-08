package com.asgard.git

import com.asgard.core.file.DirectoryFile

class LocalRepoStatus(
  val isClean: Boolean,
  val uncommittedFiles: Set<DirectoryFile>,
  val untrackedFiles: Set<DirectoryFile>,
)
