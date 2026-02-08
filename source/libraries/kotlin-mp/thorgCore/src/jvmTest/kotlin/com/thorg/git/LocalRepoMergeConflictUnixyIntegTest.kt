package com.thorg.git

import com.asgard.core.file.Directory
import com.asgard.core.file.impl.listDirectories
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.UUIDFactory
import com.asgard.git.internal.NoOpTransportConfigCallbackSetter
import com.asgard.git.internal.asAsgardDirectory
import com.asgard.gitTestTools.GitIntegTestRepoInitializer
import com.asgard.gitTestTools.GitTestUtils
import com.asgard.testTools.AsgardAssertions
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.uuidFactoryPredictable
import com.thorg.core.git.ThorgRepoFactoryInitializerImpl
import com.thorg.core.git.conflict.ThorgGitNoteConflictResolver
import com.thorg.testsetup.ThorgCoreTestFileReader
import com.thorg.testsetup.UnitTestFactory
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(LocalRepoMergeConflictUnixyIntegTest::class)
}

class LocalRepoMergeConflictUnixyIntegTest :
  AsgardDescribeSpec({
    describe("LocalRepoMergeIntegTest integ tests").config(enabledIf = {
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      )
    }) {
      ThorgCoreTestFileReader
        .getTestDir("LocalRepoMergeConflictIntegTest")
        .listDirectories()
        .forEach { testCaseDir ->
          runTest(uuidFactoryPredictable(testCaseDir.name), testCaseDir)
        }
    }
  })

private suspend fun DescribeSpecContainerScope.runTest(
  predictableUuidFactory: UUIDFactory,
  directory: Directory,
) {
  run {
    val localRepoFactory =
      ThorgRepoFactoryInitializerImpl(
        transportConfigCallbackSetter = NoOpTransportConfigCallbackSetter(),
        thorgGitNoteConflictResolver =
          ThorgGitNoteConflictResolver(
            UnitTestFactory.markdownFrontMatterSeparator(),
            UnitTestFactory.outFactory(),
          ),
        outFactory = UnitTestFactory.outFactory(),
      ).initializeFactory()

    it(directory.name) {
      val testRepoInitializer = GitIntegTestRepoInitializer()
      val emptyTestRepoPair =
        testRepoInitializer.setupEmptyTestRepoPairWithCommit(predictableUuidFactory)

      val localRepo = localRepoFactory.openLocalRepo(emptyTestRepoPair.localRepo.asAsgardDirectory())
      // Store the first commit prior to setting the local to remote contents that we will
      // push up to remote.
      val firstCommit = localRepo.currentCommitHash()

      directory
        .resolveDirectory("remote_contents")
        .copyNonHiddenContentsTo(localRepo.asDirectory())
      localRepo.checkoutBranchThatExists("master")
      localRepo.addAllToStaging()
      localRepo.commitChanges("commit-1: with remote contents")
      localRepo.pushCurrentBranchToOriginRemote()

      // We have set the remote up as we would like. Now let's set up the local.
      // First lets go back to the first commit.
      localRepo.hardResetToCommit(firstCommit)

      directory
        .resolveDirectory("local_contents")
        .copyNonHiddenContentsTo(localRepo.asDirectory())
      localRepo.checkoutBranchThatExists("master")
      localRepo.addAllToStaging()
      localRepo.commitChanges("commit-2: with local contents, should clash with remote")

      // Now for the main event: let's push with auto merge enabled.
      localRepo.pushCurrentBranchToOriginRemote(autoMerge = true)

      // Let's re-fetch and check the contents.
      localRepo.fetchCurrentBranchFromOrigin()

      GitTestUtils.replaceConflictEndWithTheirHash(localRepo.asDirectory())

      // And finally, let's check the contents to match the expected contents.
      AsgardAssertions.assertFilesMatch(
        directory.resolveDirectory("expected_contents"),
        localRepo.asDirectory(),
        shouldTrimFileContent = true,
      )
    }
  }
}
