package com.asgard.gitDrivenTest.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.out.Out
import com.asgard.core.util.time.currentMillis
import com.asgard.git.LocalRepo
import com.asgard.gitDrivenTest.GitDrivenTester
import com.asgard.gitDrivenTest.exception.GitDrivenTesterException
import com.asgard.testTools.TestVerify
import kotlinx.coroutines.CancellationException

class GitDrivenTesterImpl(
  override val repo: LocalRepo,
  private val out: Out,
) : GitDrivenTester {
  override suspend fun setStateToCommit(commitHash: String): GitDrivenTester {
    val startStampMillis = currentMillis()

    out.info("Starting to set git repo to commit=$commitHash")

    // Just performing a hard reset is not enough since that doesn't
    // account for files that are not tracked by git.
    // Hence, we will first add all the files and then perform a hard reset.
    repo.addAllToStaging()

    hardResetTo(commitHash)

    val millisTaken = currentMillis() - startStampMillis
    out.info(
      "Git repo is set to desired commit",
      Val(millisTaken, ValType.METRIC_MILLIS, name = "millis_taken_to_set_git_driven_tester_repo_to_commit"),
      Val(commitHash, ValType.GIT_COMMIT_HASH),
      Val(repo.asDirectory().path.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "Git repo path"),
      Val(repo.getCommitMessageAtHEAD(), ValType.GIT_COMMIT_MSG, description = "Commit Message at git HEAD"),
    )

    return this
  }

  private suspend fun hardResetTo(commitHash: String) {
    try {
      repo.hardResetToCommit(commitHash)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      val msg =
        MessageWithValues(
          "Failed to reset GitDrivenTester to desired hash.",
          Val(commitHash, ValType.GIT_COMMIT_HASH, "commitHash"),
        )

      throw GitDrivenTesterException(msg, exc)
    }
  }

  override suspend fun validateStateMatchesCommit(commitHash: String) {
    repo.softResetToCommit(commitHash)

    repo.addAllToStaging()

    val status = repo.status()

    TestVerify.verify(
      status.isClean &&
        status.uncommittedFiles.isEmpty() &&
        status.untrackedFiles.isEmpty(),
      "Git repo does not match the expected commit=$commitHash. " +
        "The isClean of status is ${status.isClean}. " +
        "It has uncommitted files=${status.uncommittedFiles} " +
        "or untracked files=${status.untrackedFiles}",
    )
  }

  override fun repoDirectory(): Directory = repo.asDirectory()
}
