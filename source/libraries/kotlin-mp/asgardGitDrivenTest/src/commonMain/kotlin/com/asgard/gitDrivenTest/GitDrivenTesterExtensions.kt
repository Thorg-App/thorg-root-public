package com.asgard.gitDrivenTest

suspend fun GitDrivenTester.setStateToKnownCommit(knownCommit: KnownCommit): GitDrivenTester {
  this.setStateToCommit(knownCommit.commitHash)

  return this
}
