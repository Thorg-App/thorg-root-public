package com.asgard.gitDrivenTest

import com.asgard.core.out.Out
import com.asgard.gitDrivenTest.impl.GitDrivenTesterImpl

class GitDrivenTesterFactory(
  private val testDataFactory: TestDataFactory,
  private val out: Out,
) {
  suspend fun createTester(additionalTestFolderPrefix: String): GitDrivenTester {
    val repo = testDataFactory.getSubmoduleTestDataAsNewTmpDir(additionalTestFolderPrefix)

    return GitDrivenTesterImpl(repo, out)
  }
}
