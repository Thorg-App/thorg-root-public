package com.asgard.git.internal

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.git.LocalRepo
import com.asgard.git.LocalRepoStatus
import com.asgard.git.data.Branch
import com.asgard.git.data.diff.DiffResult
import kotlinx.coroutines.withContext

/** Decorates longer running [LocalRepo] methods with co-routines. */
class LocalRepoCoRoutineDecorator(
  private val localRepo: LocalRepo,
  private val dispatcherProvider: DispatcherProvider,
) : LocalRepo {
  override suspend fun createAndCheckoutNewBranch(branchName: String) {
    withContext(dispatcherProvider.io()) {
      localRepo.createAndCheckoutNewBranch(branchName)
    }
  }

  override suspend fun currentBranchName(): String =
    withContext(dispatcherProvider.io()) {
      localRepo.currentBranchName()
    }

  override suspend fun currentCommitHash(): String =
    withContext(dispatcherProvider.io()) {
      localRepo.currentCommitHash()
    }

  override fun absolutePathToRepoRoot(): String = localRepo.absolutePathToRepoRoot()

  override fun pathToRepoRoot(): FilePath = localRepo.pathToRepoRoot()

  override fun asDirectory(): Directory = localRepo.asDirectory()

  override suspend fun addAllToStaging() {
    withContext(dispatcherProvider.io()) {
      localRepo.addAllToStaging()
    }
  }

  override suspend fun deleteBranchAtOrigin(branchName: String) {
    withContext(dispatcherProvider.io()) {
      localRepo.deleteBranchAtOrigin(branchName)
    }
  }

  override suspend fun pushCurrentBranchToOriginRemote(autoMerge: Boolean) {
    withContext(dispatcherProvider.io()) {
      localRepo.pushCurrentBranchToOriginRemote(autoMerge)
    }
  }

  override suspend fun commitChanges(commitMsg: String) {
    withContext(dispatcherProvider.io()) {
      localRepo.commitChanges(commitMsg)
    }
  }

  override suspend fun checkoutBranchThatExists(branchName: String) {
    withContext(dispatcherProvider.io()) {
      localRepo.checkoutBranchThatExists(branchName)
    }
  }

  override suspend fun softResetToCommit(commitRevString: String) {
    withContext(dispatcherProvider.io()) {
      localRepo.softResetToCommit(commitRevString)
    }
  }

  override suspend fun hardResetToCommit(commitRevString: String) {
    withContext(dispatcherProvider.io()) {
      localRepo.hardResetToCommit(commitRevString)
    }
  }

  override suspend fun status(): LocalRepoStatus =
    withContext(dispatcherProvider.io()) {
      localRepo.status()
    }

  override suspend fun initAndUpdateSubmodules() {
    withContext(dispatcherProvider.io()) {
      localRepo.initAndUpdateSubmodules()
    }
  }

  override suspend fun getCommitMessageAtCommit(commitRevString: String): String =
    withContext(dispatcherProvider.io()) {
      localRepo.getCommitMessageAtCommit(commitRevString)
    }

  override suspend fun pullCurrentBranchFromOriginRemote() {
    withContext(dispatcherProvider.io()) {
      localRepo.pullCurrentBranchFromOriginRemote()
    }
  }

  override suspend fun fetchCurrentBranchFromOrigin() {
    withContext(dispatcherProvider.io()) {
      localRepo.fetchCurrentBranchFromOrigin()
    }
  }

  override suspend fun getBranchesOriginatingFromCommit(revString: String): List<Branch> =
    withContext(dispatcherProvider.io()) {
      localRepo.getBranchesOriginatingFromCommit(revString)
    }

  override suspend fun addSubmodule(
    sshUrl: String,
    relativePath: String,
  ) {
    withContext(dispatcherProvider.io()) {
      localRepo.addSubmodule(sshUrl, relativePath)
    }
  }

  override suspend fun initAndUpdateSubmodulesRecursively() {
    withContext(dispatcherProvider.io()) {
      localRepo.initAndUpdateSubmodulesRecursively()
    }
  }

  override suspend fun submodules(): List<LocalRepo> =
    withContext(dispatcherProvider.io()) {
      localRepo.submodules()
    }

  override suspend fun getDiffBetweenRevisions(
    oldRevision: String,
    newRevision: String,
    pathFilter: String?,
  ): DiffResult =
    withContext(dispatcherProvider.io()) {
      localRepo.getDiffBetweenRevisions(oldRevision, newRevision, pathFilter)
    }

  override suspend fun listTrackedFiles(withSubmoduleFiles: Boolean): List<FilePath> =
    withContext(dispatcherProvider.io()) {
      localRepo.listTrackedFiles(withSubmoduleFiles)
    }

  override fun toString(): String = localRepo.toString()
}
