package com.asgard.gitDrivenTest

import com.asgard.core.out.OutFactory
import com.asgard.git.LocalRepoFactory
import com.asgard.gitDrivenTest.CacheHolder.Companion.gitDrivenTesterCache
import com.asgard.testTools.TestPathMakerV2

class CacheHolder {
  companion object {
    var gitDrivenTesterCache: GitDrivenTester? = null
  }
}

actual suspend fun gitDrivenTester(
  outFactory: OutFactory,
  reuseCopiedRepo: Boolean,
  rootTmpDir: String,
  localRepoFactory: LocalRepoFactory,
  additionalTestFolderPrefix: String,
): GitDrivenTester {
  val out = outFactory.getOutForClass(GitDrivenTester::class)
  out.info("Getting GitDrivenTester instance...")

  val testDataFactory =
    TestDataFactoryCommon(
      testPathMakerV2 = TestPathMakerV2(rootTmpDir),
      localRepoFactory = localRepoFactory,
      outFactory = outFactory,
    )

  if (reuseCopiedRepo) {
    out.info("Reusing GitDrivenTester repo...")
    if (gitDrivenTesterCache == null) {
      out.info("Creating GitDrivenTester instance...")

      gitDrivenTesterCache =
        GitDrivenTesterFactory(
          testDataFactory,
          out,
        ).createTester(additionalTestFolderPrefix)
    }

    out.info("Returning GitDrivenTester instance that is now cached...")
    return gitDrivenTesterCache!!
  }

  return GitDrivenTesterFactory(
    testDataFactory,
    out,
  ).createTester(additionalTestFolderPrefix)
}
