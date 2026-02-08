package com.asgard.git.internal

import com.asgard.core.file.File
import com.asgard.git.ConflictResolutionStrategy
import com.asgard.git.GitConflictResolver

class GitConflictResolverImpl(
  private val resolutionStrategy: ConflictResolutionStrategy,
  private val parser: GitConflictingFileParser = GitConflictingFileParser(),
) : GitConflictResolver {
  override suspend fun resolveConflicts(file: File): String {
    val conflictFile = parser.parse(file)

    return resolutionStrategy.resolve(conflictFile)
  }
}
