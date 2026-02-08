package com.asgard.git.internal

import com.asgard.git.ConflictResolutionStrategy
import com.asgard.git.data.GitConflictingFile

// not private so it can be used in tests in common and jvm folders
internal fun conflictResolutionStrategy(func: (conflictingFile: GitConflictingFile) -> String): ConflictResolutionStrategy =
  object : ConflictResolutionStrategy {
    override fun resolve(conflictingFile: GitConflictingFile): String = func(conflictingFile)
  }
