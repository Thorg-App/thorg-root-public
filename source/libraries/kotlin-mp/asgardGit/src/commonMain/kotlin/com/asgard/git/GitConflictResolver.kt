package com.asgard.git

import com.asgard.core.file.File
import com.asgard.git.data.GitConflictingFile
import com.asgard.git.internal.GitConflictResolverImpl

interface GitConflictResolver {
  /**
   * Resolves conflicts in the given file and returns the resolved content.
   *
   * Line endings are normalized to LF (`\n`) in the returned content.
   */
  suspend fun resolveConflicts(file: File): String
}

interface ConflictResolutionStrategy {
  fun resolve(conflictingFile: GitConflictingFile): String
}

class NoOpGitConflictResolver : GitConflictResolver {
  override suspend fun resolveConflicts(file: File): String = file.readText()
}

class GitConflictResolverFactory {
  fun create(resolutionStrategy: ConflictResolutionStrategy): GitConflictResolver = GitConflictResolverImpl(resolutionStrategy)
}
