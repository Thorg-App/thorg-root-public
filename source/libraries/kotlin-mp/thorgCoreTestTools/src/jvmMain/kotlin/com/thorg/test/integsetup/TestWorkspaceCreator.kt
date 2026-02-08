package com.thorg.test.integsetup

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.file.impl.listDirectories
import com.asgard.testTools.TestPathMakerV2
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.test.ThorgCoreTestFileProviderV1
import com.thorg.testsetup.data.CopiedAndDestWorkspace
import io.kotest.common.runBlocking
import io.kotest.matchers.shouldBe

private var instance: TestWorkspaceCreator? = null

/**
 * Class responsible for helping to create workspaces.
 *
 * [TestWorkspaceCreator Note](thorg://notes/7mj3lnrztpdej2o32vigp7l)
 * */
@AnchorPoint("anchor_point.DCnLgoMTQ2Vph0lrSxeip7If")
class TestWorkspaceCreator(
  private val testFileProvider: ThorgCoreTestFileProviderV1,
  private val testPathMaker: TestPathMakerV2,
) {
  companion object {
    fun instance(): TestWorkspaceCreator {
      if (instance == null) {
        instance =
          TestWorkspaceCreator(
            ThorgCoreTestFileProviderV1JVM
              .instance(),
            TestPathMakerV2.instance(),
          )
      }

      return instance!!
    }
  }

  /** Creates a brand-new workspace. Does not do any Thorg initialization.
   *
   *  Vault names:
   *  - vault-1
   *  - vault-2
   *  */
  fun createNewWorkspaceWith2Vaults(partOfWorkspaceDirName: String): DirectoryWorkspace =
    runBlocking {
      val destinationDir = testPathMaker.getBrandNewFolderInTmpDir("workspace__${partOfWorkspaceDirName}__")

      val sourceWorkspace = testFileProvider.getTestFolder("workspace_with_2_vaults")
      sourceWorkspace.verifyExists()

      sourceWorkspace.copyRecursivelyTo(destinationDir)

      DirectoryWorkspace.standard(destinationDir)
    }

  /** Creates a brand-new workspace. Does not do any Thorg initialization.
   *
   *  Vault name: vault-1
   *  */
  suspend fun createNewWorkspaceWith1Vault(partOfWorkspaceDirName: String): DirectoryWorkspace {
    val destinationDir = testPathMaker.getBrandNewFolderInTmpDir("workspace__${partOfWorkspaceDirName}__")

    val sourceWorkspace = testFileProvider.getTestFolder("workspace_with_1_vault")

    sourceWorkspace.copyRecursivelyTo(destinationDir)

    return DirectoryWorkspace.standard(destinationDir)
  }

  suspend fun createNewWorkspaceWith1VaultPopulated(
    partOfWorkspaceDirName: String,
    filterNotesStartWith: FilterNotesStartWith,
  ): CopiedAndDestWorkspace {
    val workspaceDir = createNewWorkspaceWith1Vault(partOfWorkspaceDirName)
    val vault = getExpectedVault(workspaceDir)

    val preCopied =
      TestNoteProvider
        .instance()
        .preCopyToStagingThatStartWith(
          finalDestinationDir = vault,
          startWith = filterNotesStartWith,
        )

    val copied =
      preCopied.stagedAsIs
        .moveToDestinationDirectory()

    return CopiedAndDestWorkspace(copied, preCopied, workspaceDir)
  }

  suspend fun createNewWorkspaceWith1VaultPopulated(
    partOfWorkspaceDirName: String,
    howManyNotes: Int,
  ): CopiedAndDestWorkspace {
    val workspaceDir = createNewWorkspaceWith1Vault(partOfWorkspaceDirName)
    val vault = getExpectedVault(workspaceDir)

    val preCopied =
      TestNoteProvider
        .instance()
        .preCopyToStaging(
          howManyNotes = howManyNotes,
          finalDestinationDir = vault,
        )

    val copied = preCopied.stagedAsIs.moveToDestinationDirectory()

    return CopiedAndDestWorkspace(copied, preCopied, workspaceDir)
  }

  private fun getExpectedVault(workspaceDir: DirectoryWorkspace): Directory {
    // Populate the workspace using TestNoteProvider
    val vault =
      workspaceDir
        .listDirectories()
        .first {
          it.name == "vault-1"
        }

    vault.name shouldBe "vault-1"
    return vault
  }
}
