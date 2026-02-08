package com.thorg.core.git

import com.asgard.core.data.value.HighlightTrait
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.toJavaFile
import com.asgard.core.out.impl.for_tests.testout.toOutForTests
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.core.util.env
import com.asgard.core.util.uuidFactory
import com.asgard.core.util.verify
import com.asgard.ssh.NonMobileDefaultSSHKeyKeyPathProvider
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isLocalGitServerIntegTestEnabled
import com.thorg.core.git.JGitLocalRemoteTestUtil.Companion.cloneAndInitIntoBrandNewDir
import com.thorg.core.git.conflict.ThorgGitNoteConflictResolver
import com.thorg.core.testutil.TF
import com.thorg.testsetup.UnitTestFactory
import io.kotest.common.ExperimentalKotest
import org.eclipse.jgit.api.Git

data class RemoteRepoInfo(
  val sshUrl: String,
  val nameWithoutGitSuffix: String,
)

data class LocallyClonedRepoInfo(
  val remoteRepoInfo: RemoteRepoInfo,
  val thorgLocalRepo: ThorgLocalRepo,
)

data class NestedClonedRepoInfo(
  val l1: LocallyClonedRepoInfo,
  /** This level lives inside l1 as submodule. */
  val l2: LocallyClonedRepoInfo,
)

/**
 * Utility class for helping to deal with locally hosted 'remote' GIT repos
 * that are powered by SSH server.
 *
 * Refer to [local-git-server integ test](thorg://notes/8108ajm10xtprarqnf5b21m)
 * for more information.
 *
 * Also related documentation to find at
 * [Setup Local GIT SSH Server on Mac](http://www.glassthought.com/notes/ulw9ti13qcwnwjy5vbah4ua)
 * */
class JGitLocalRemoteTestUtil {
  companion object {
    private const val GIT_SERVER_DIR_NAME_IN_HOME = "thorg-test-data-git-server"
    private val thorgLocalRepoFactory = thorgLocalRepoFactory()
    private val out = CommonTestFactory.out(JGitLocalRemoteTestUtil::class)

    /**
     * Creates brand new remote repo locally on the file system.
     *
     * Returns SSH URL for initialized repo
     * */
    suspend fun createBrandNewRemoteRepoLocally(prefix: String): RemoteRepoInfo {
      // Create a clean slate of remote repository.
      val repoName = prefix + "-" + System.currentTimeMillis()
      cleanInitializeRemoteRepo(repoName)

      return RemoteRepoInfo(getRemoteRepoSSH(repoName), repoName)
    }

    suspend fun cloneAndInitIntoBrandNewDir(remoteRepoInfo: RemoteRepoInfo): LocallyClonedRepoInfo {
      val cloned =
        thorgLocalRepoFactory.cloneAndInitThorgLocalRepo(
          remoteRepoInfo.sshUrl,
          generateBrandNewLocalPathForRepo(remoteRepoInfo.nameWithoutGitSuffix),
        )

      val locallyClonedRepoInfo =
        LocallyClonedRepoInfo(
          remoteRepoInfo,
          cloned,
        )

      out.debug("Cloned repo to brand new directory", values = {
        listOf(
          Val(
            cloned.directory.absoluteNormalizedPathStr,
            ValType.FILE_PATH_STRING,
            highlightedTrait = HighlightTrait.HIGHLIGHTED,
          ),
        )
      })

      return locallyClonedRepoInfo
    }

    private fun generateBrandNewLocalPathForRepo(repoNameWithoutGitSuffix: String) =
      filePath("/tmp/$repoNameWithoutGitSuffix-clone-${uuidFactory().randomUUID()}")

    private suspend fun cleanInitializeRemoteRepo(repoNameWithoutGitSuffix: String) {
      getRemoteRepoFilePath(repoNameWithoutGitSuffix)
        .toFile()
        .delete()
        .verifyDoesNotExist()

      initializeRemoteRepo(repoNameWithoutGitSuffix)
    }

    private suspend fun initializeRemoteRepo(repoName: String) {
      val remoteDirFile =
        getRemoteRepoFilePath(repoName)
          .toFile()

      // Initialize the bare repository, if it's not initialized already.
      Git
        .init()
        .setBare(true)
        .setDirectory(
          remoteDirFile.toJavaFile(),
        ).call()
        .use {
          out.info(
            "Git 'remote' repository at " + remoteDirFile.absoluteNormalizedPathStr,
          )
        }
    }

    private fun getRemoteRepoSSH(repoNameWithoutGitSuffix: String): String {
      verifyNoGitSuffix(repoNameWithoutGitSuffix)

      return "ssh://${env("USER")}@localhost:22${getRemoteRepoFilePath(repoNameWithoutGitSuffix)}"
    }

    private fun getRemoteRepoFilePath(repoNameWithoutGitSuffix: String): FilePath {
      verifyNoGitSuffix(repoNameWithoutGitSuffix)

      return filePath(
        // Switching from 'env("HOME"),' to /tmp so that we do not need to be concerned
        // with growing home directory if we switch the remote repo to be GUID like.
        getTmpDirRootCanonical(),
        GIT_SERVER_DIR_NAME_IN_HOME,
        "repos",
        "$repoNameWithoutGitSuffix.git",
      )
    }

    private fun verifyNoGitSuffix(repoNameWithoutGitSuffix: String) {
      verify(
        !repoNameWithoutGitSuffix.endsWith(".git"),
        "Repo name=$repoNameWithoutGitSuffix must not end with '.git'.",
      )
    }

    private fun thorgLocalRepoFactory() =
      ThorgLocalRepoFactoryImpl.standard(
        TF.outFactory,
        NonMobileDefaultSSHKeyKeyPathProvider(),
        ThorgGitNoteConflictResolver(
          UnitTestFactory.markdownFrontMatterSeparatorRejoiner(),
          TF.outFactory,
        ),
      )
  }
}

@OptIn(ExperimentalKotest::class)
class ThorgLocalRepoImplIntegTest :
  AsgardDescribeSpec(
    {
      val out = CommonTestFactory.out(ThorgLocalRepoImplIntegTest::class).toOutForTests()

      describe("ThorgLocalRepoImplTest tests using local GIT server:").config(enabledIf = { isLocalGitServerIntegTestEnabled() }) {

        it("GIVEN simple single layer WHEN clone-modify-push-clone THEN changes reflected.") {
          // Create a clean slate of remote repository.
          val l1RepoInfo = JGitLocalRemoteTestUtil.createBrandNewRemoteRepoLocally("repo-l1")
          val clonedRepo1 = cloneAndInitIntoBrandNewDir(l1RepoInfo).thorgLocalRepo
          val file1Name = "file-1"
          val expectedFile1Content = "file-1-content"
          // Modify the contents of the cloned repo.
          clonedRepo1.directory
            .resolve(file1Name)
            .writeText(expectedFile1Content)
          // Push the changes.
          clonedRepo1
            .addAllAndCommit()
            .pushMergeToMainTip()
          // Validate that the contents have been pushed, by cloning
          // the repo again, into a different directory.
          val clonedRepo2 = cloneAndInitIntoBrandNewDir(l1RepoInfo).thorgLocalRepo
          clonedRepo2.directory
            .resolve(file1Name)
            .verifyExists()
            .verifyContentEquals(expectedFile1Content)
          out.passedTest("Brand new single layer repo clone-modify-push-clone.")
        }

        /**
         * Double layer repo means that we have a repo that has a submodule.
         *
         * L1 will be the main repo and L2 will be the submodule.
         * */
        describe("GIVEN_double_layer_remote_repo (repo (l1) with submodule (l2))") {

          val l2RelativePathInL1 = "l2"

          suspend fun describeSetup(): NestedClonedRepoInfo {
            val l1RemoteInfo = JGitLocalRemoteTestUtil.createBrandNewRemoteRepoLocally("repo-l1")
            val l2RemoteInfo = JGitLocalRemoteTestUtil.createBrandNewRemoteRepoLocally("repo-l2")

            val l1ClonedOrig = cloneAndInitIntoBrandNewDir(l1RemoteInfo).thorgLocalRepo
            l1ClonedOrig.directory.resolve("l1-file").writeText("l1-file-content")
            l1ClonedOrig.addAllAndCommit().pushMergeToMainTip()

            val l2ClonedOrig = cloneAndInitIntoBrandNewDir(l2RemoteInfo).thorgLocalRepo
            l2ClonedOrig.directory.resolve("l2-file").writeText("l2-file-content")
            l2ClonedOrig.addAllAndCommit().pushMergeToMainTip()

            // Now we need to make l2 a submodule of l1:
            l1ClonedOrig.asgardLocalRepo.addSubmodule(l2RemoteInfo.sshUrl, l2RelativePathInL1)

            // Skip submodule path validation (need to confirm whether this is still needed)
            l1ClonedOrig.addAllAndCommit()
            l1ClonedOrig.pushMergeToMainTip()

            return NestedClonedRepoInfo(
              LocallyClonedRepoInfo(l1RemoteInfo, l1ClonedOrig),
              LocallyClonedRepoInfo(l2RemoteInfo, l2ClonedOrig),
            )
          }

          val original = describeSetup()

          describe("WHEN modified layer-1 and added, committed, pushed at L1") {

            val newFileInL1 = "new-file-in-l1"
            val newFileInL1Content = "modified at L1, added, committed, pushed at L1 - file content."

            original.l1.thorgLocalRepo.asgardLocalRepo
              .asDirectory()
              .resolve(newFileInL1)
              .writeText(newFileInL1Content)

            // Add, Commit, Push at L1
            original.l1.thorgLocalRepo
              .addAllAndCommit()
              .pushMergeToMainTip()

            it("THEN new clone of L1 contains updates .") {
              val newL1 = cloneAndInitIntoBrandNewDir(original.l1.remoteRepoInfo)

              newL1.thorgLocalRepo.directory
                .resolve(newFileInL1)
                .verifyExists()
                .verifyContentEquals(newFileInL1Content)
            }
          }

          describe("WHEN modified layer-2 and added, committed, pushed at L1") {
            val newFileInL2 = "new-file-in-l2"
            val newFileInL2Content = "modified at L2, added, committed, pushed at L1 - file content."

            // Write the file in L2
            original.l1.thorgLocalRepo.asgardLocalRepo
              .submodules()[0]
              .asDirectory()
              .resolve(newFileInL2)
              .writeText(newFileInL2Content)

            // Add, Commit, Push at L1
            original.l1.thorgLocalRepo
              .addAllAndCommit()
              .pushMergeToMainTip()

            it("THEN new clone of L1 contains updates that live in L2.") {
              val newL1 = cloneAndInitIntoBrandNewDir(original.l1.remoteRepoInfo)

              newL1.thorgLocalRepo.directory
                .resolveDirectory(l2RelativePathInL1)
                .resolve(newFileInL2)
                .verifyExists()
                .verifyContentEquals(newFileInL2Content)
            }
          }
        }
      }
    },
  )

suspend fun main(args: Array<String>) {
  AsgardKoTestRunner.run(
    ThorgLocalRepoImplIntegTest::class,
  )
}

// TODO: see list below
// - Test HEAD can go to multiple 'main' named branches -> Exception.
// - Test HEAD can go to multiple 'main' named branches on submodule -> Exception.
// - HEAD is behind main in a submodule.
// - test_single_layer_HEAD_is_behind_main_branch
// - thorg-main is behind main in a submodule.

fun File.verifyContentEquals(expected: String): File {
  val actual = this.readText()

  if (actual == expected) {
    return this
  } else {
    throw AsgardVerifyException(
      "File=$this content does not match expected content. Expected content=$expected actual file content=$actual",
    )
  }
}
