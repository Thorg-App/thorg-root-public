package com.thorg.core.testutil

import com.asgard.gitDrivenTest.GitDrivenTester
import com.thorg.core.testing.TestDataCommit

suspend fun GitDrivenTester.setStateTo(commit: TestDataCommit): GitDrivenTester {
  this.setStateToCommit(commit.commitHash)

  return this
}
