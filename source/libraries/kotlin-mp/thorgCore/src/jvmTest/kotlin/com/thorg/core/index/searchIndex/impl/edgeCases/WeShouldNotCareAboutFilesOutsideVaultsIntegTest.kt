package com.thorg.core.index.searchIndex.impl.edgeCases

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.testutil.extensions.writeNoteLikeContent
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest

/** [Ignore Nested Notes or Vaults Out of Vault](thorg://notes/0vq4o2n92u7abyadift7rnp) */
@OptIn(ExperimentalKotest::class)
class WeShouldNotCareAboutFilesOutsideVaultsIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(WeShouldNotCareAboutFilesOutsideVaultsIntegTest::class)
      val simpleClassName = WeShouldNotCareAboutFilesOutsideVaultsIntegTest::class.simpleName!!

      describe("[$simpleClassName]: GIVEN one note in vault, one nested in vault, one in siblind directory, one in worksapce")
        .config(isIntegTestEnabled()) {
          val vault = kernel.workspace().getVaults().first()

          // Create valid note
          val note =
            kernel.createNewNote(
              noteName = "valid-note-1",
              vault = vault,
            )

          // Create note nested in vault:
          val noteLikeNestedInVault =
            vault.directory
              .resolve("dir1")
              .toDirectory()
              .mkdirs()
              .resolve("nested-note-1.md")
              .writeNoteLikeContent()

          // Create note in another directory outside of vault:
          val noteLikeInNonVaultDirectoryUnderWorkspace =
            kernel
              .workspace()
              .directoryWorkspace
              .resolve("non-vault")
              .toDirectory()
              .mkdirs()
              .resolve("note-outside-of-vault.md")
              .writeNoteLikeContent()

          // Create note in workspace:
          val noteLikeInWorksapcde =
            kernel
              .workspace()
              .directoryWorkspace
              .resolve("note-in-workspace.md")
              .writeNoteLikeContent()

          // Finally let's allow index to settle and get into the tests,
          //
          // Note: we don't split up individual note into its own setup to save on settling time.
          kernel.awaitZeroOutstandingEventsWithMinDelay()

          it("THEN we should be able to find valid note in vault") {
            kernel.asserter.assertSearchableById(note.id)
          }

          it("THEN we should NOT find nested note") {
            kernel.asserter.assertNotSearchableById(noteLikeNestedInVault.id)
          }

          it("THEN we should NOT find note in non-vault directory under workspace") {
            kernel.asserter.assertNotSearchableById(noteLikeInNonVaultDirectoryUnderWorkspace.id)
          }

          it("THEN we should NOT find note in workspace") {
            kernel.asserter.assertNotSearchableById(noteLikeInWorksapcde.id)
          }
        }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
