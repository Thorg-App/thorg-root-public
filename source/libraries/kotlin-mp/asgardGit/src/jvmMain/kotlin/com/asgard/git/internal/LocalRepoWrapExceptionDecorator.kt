package com.asgard.git.internal

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.git.LocalRepo
import com.asgard.git.LocalRepoStatus
import com.asgard.git.data.Branch
import com.asgard.git.data.diff.DiffResult
import com.asgard.git.exception.AsgardGitDiffException
import com.asgard.git.exception.AsgardGitException
import kotlinx.coroutines.CancellationException

/**
 *  Synchronous (runs on the calling thread) Java implementation of [LocalRepo]
 *  wraps JGit exceptions into library agnostic [AsgardGitException].
 *
 *  Note started the implementation by wrapping only JGit 'Exception'
 *  However, we might get other exceptions like JSch Exception. So, switched to
 *  wrapping all exceptions, which also allows us to move this class to commonMain.
 *  */
class LocalRepoWrapExceptionDecorator(
  private val localRepo: LocalRepo,
) : LocalRepo {
  override suspend fun createAndCheckoutNewBranch(branchName: String) {
    try {
      localRepo.createAndCheckoutNewBranch(branchName)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to create and checkout new branch",
        exc,
        Val(branchName, ValType.GIT_BRANCH_NAME),
      )
    }
  }

  override suspend fun checkoutBranchThatExists(branchName: String) {
    try {
      localRepo.checkoutBranchThatExists(branchName)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to checkout branch",
        exc,
        Val(branchName, ValType.GIT_BRANCH_NAME, "branch_that_we_failed_to_checkout"),
      )
    }
  }

  override suspend fun softResetToCommit(commitRevString: String) {
    try {
      localRepo.softResetToCommit(commitRevString)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to soft reset to commit",
        exc,
        Val(commitRevString, ValType.GIT_COMMIT_HASH),
      )
    }
  }

  override suspend fun hardResetToCommit(commitRevString: String) {
    try {
      localRepo.hardResetToCommit(commitRevString)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to hard reset to commit",
        exc,
        Val(commitRevString, ValType.GIT_COMMIT_HASH),
      )
    }
  }

  override suspend fun status(): LocalRepoStatus {
    try {
      return localRepo.status()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to get status", exc)
    }
  }

  override suspend fun initAndUpdateSubmodules() {
    try {
      localRepo.initAndUpdateSubmodules()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to init and update submodules", exc)
    }
  }

  override suspend fun getCommitMessageAtCommit(commitRevString: String): String {
    try {
      return localRepo.getCommitMessageAtCommit(commitRevString)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to get commit message at commit",
        exc,
        Val(commitRevString, ValType.GIT_REV_STRING),
      )
    }
  }

  override suspend fun pullCurrentBranchFromOriginRemote() {
    try {
      localRepo.pullCurrentBranchFromOriginRemote()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to pull", exc)
    }
  }

  override suspend fun fetchCurrentBranchFromOrigin() {
    try {
      localRepo.fetchCurrentBranchFromOrigin()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to fetch", exc)
    }
  }

  override suspend fun getBranchesOriginatingFromCommit(revString: String): List<Branch> {
    try {
      return localRepo.getBranchesOriginatingFromCommit(revString)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to get branches originating from commit",
        exc,
        Val(revString, ValType.GIT_REV_STRING),
      )
    }
  }

  override suspend fun addSubmodule(
    sshUrl: String,
    relativePath: String,
  ) {
    try {
      localRepo.addSubmodule(sshUrl, relativePath)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to add submodule",
        exc,
        Val(sshUrl, ValType.GIT_REPO_URL),
        Val(relativePath, ValType.FILE_PATH_STRING, "relative_path"),
      )
    }
  }

  override suspend fun initAndUpdateSubmodulesRecursively() {
    try {
      localRepo.initAndUpdateSubmodulesRecursively()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to init and update submodules recursively", exc)
    }
  }

  override suspend fun submodules(): List<LocalRepo> {
    try {
      return localRepo.submodules()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to get submodules", exc)
    }
  }

  override suspend fun currentBranchName(): String {
    try {
      return localRepo.currentBranchName()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to get current branch name", exc)
    }
  }

  override suspend fun currentCommitHash(): String {
    try {
      return localRepo.currentCommitHash()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to get current commit hash", exc)
    }
  }

  override suspend fun addAllToStaging() {
    try {
      localRepo.addAllToStaging()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to add all files to git", exc)
    }
  }

  override suspend fun deleteBranchAtOrigin(branchName: String) {
    try {
      localRepo.deleteBranchAtOrigin(branchName)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException(
        "Failed to delete branch name at origin",
        exc,
        Val(branchName, ValType.GIT_BRANCH_NAME),
      )
    }
  }

  override suspend fun pushCurrentBranchToOriginRemote(autoMerge: Boolean) {
    try {
      localRepo.pushCurrentBranchToOriginRemote(autoMerge)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to push changes to remote", exc)
    }
  }

  override suspend fun commitChanges(commitMsg: String) {
    try {
      localRepo.commitChanges(commitMsg)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to commit changes", exc)
    }
  }

  override fun toString(): String {
    try {
      return localRepo.toString()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to get string representation of local repo", exc)
    }
  }

  override fun absolutePathToRepoRoot(): String {
    try {
      return localRepo.absolutePathToRepoRoot()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      // Cannot use buildContextAwareException here because it
      // calls absolutePathToRepoRoot()
      throw AsgardGitException("Failed to get file path of local repo", exc)
    }
  }

  override fun pathToRepoRoot(): FilePath {
    try {
      return localRepo.pathToRepoRoot()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to get file path of local repo", exc)
    }
  }

  override fun asDirectory(): Directory {
    try {
      return localRepo.asDirectory()
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw buildContextAwareException("Failed to get directory of local repo", exc)
    }
  }

  override suspend fun getDiffBetweenRevisions(
    oldRevision: String,
    newRevision: String,
    pathFilter: String?,
  ): DiffResult {
    try {
      return localRepo.getDiffBetweenRevisions(oldRevision, newRevision, pathFilter)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      if (exc is AsgardGitDiffException) throw exc

      throw AsgardGitDiffException(
        "Failed to get diff between revisions",
        oldRevision,
        newRevision,
        exc,
      )
    }
  }

  override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> {
    try {
      return localRepo.listTrackedFiles(withSubmoduleFiles)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      if (exc is AsgardGitException) throw exc

      throw buildContextAwareException(
        "Failed to list tracked files",
        exc,
        Val(withSubmoduleFiles, ValType.BOOLEAN, "with_submodule_files"),
      )
    }
  }

  private fun buildContextAwareException(
    msg: String,
    exc: Exception,
    vararg values: Val,
  ): AsgardGitException =
    AsgardGitException(
      msg,
      exc,
      Val(absolutePathToRepoRoot(), ValType.FILE_NAME, "repo_path"),
      *values,
    )
}
