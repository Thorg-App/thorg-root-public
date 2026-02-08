package com.thorg.core.index.linkIndex.addition.oneToManyTyozkaCase.dataProviderPowered

import com.asgard.core.file.Directory
import com.asgard.testTools.TestPathMakerV2
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.markdown.parse.data.ParsedNoteLink.Type
import com.thorg.testsetup.extensions.createVault
import com.thorg.testsetup.linkIndex.LinkedTestNote
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.maps.shouldHaveSize

/**
 * [Use case: Same Name Target Note in 2nd Vault ("Tyozka" Problem)](thorg://notes/ac7mcukuffqwhrj45xaf8xi) */
class TyozkaTestDataProvider private constructor(
  val workspaceDir: DirectoryWorkspace,
  val howManyTargetNotes: Int,
) {
  companion object {
    val ORIGIN_VAULT_NAME = "origin-vault"

    // We need target note name to stay the same while varying the vaults
    val TARGET_NOTE_NAME = "target-note"

    suspend fun standard(howManyTargetNotes: Int): TyozkaTestDataProvider {
      val workspaceDir =
        DirectoryWorkspace.standard(
          TestPathMakerV2.instance().getBrandNewFolderInTmpDir("workspace", mkdirs = true),
        )

      preCreateExpectedVaults(workspaceDir, howManyTargetNotes)

      return TyozkaTestDataProvider(workspaceDir, howManyTargetNotes)
    }

    private fun preCreateExpectedVaults(
      workspaceDir: DirectoryWorkspace,
      howManyTargetNotes: Int,
    ) {
      workspaceDir.createVault(ORIGIN_VAULT_NAME)

      (1..howManyTargetNotes).forEach {
        workspaceDir.createVault(targetVaultName(it))
      }
    }

    private fun targetVaultName(vaultNumber: Int) = "target-vault-$vaultNumber"
  }

  suspend fun writeTyozkaTestDataToFileSystem(): TestData {
    val originNote = createOriginNote()
    val targetNotes = createTargetNotes()

    val typeOfLink = Type.WIKI
    val location = originNote.addLinkWithoutModifyingExpectedData(TARGET_NOTE_NAME, typeOfLink).location

    targetNotes.forEach { targetNote ->
      originNote.recordRelationshipInExpectedDataWithoutModifyingMarkdown(location, targetNote, typeOfLink)
    }

    return TestData(workspaceDir, originNote, targetNotes)
  }

  private suspend fun createOriginNote(): LinkedTestNote {
    val originNote =
      LinkedTestNote.newNote(
        workspaceDir,
        ORIGIN_VAULT_NAME,
        "origin-note",
        shouldCreateVaultDir = false,
      )
    return originNote
  }

  private suspend fun createTargetNotes(): List<LinkedTestNote> {
    val targetNotes =
      (1..howManyTargetNotes).map {
        val targetNote =
          LinkedTestNote.newNote(
            workspaceDir,
            targetVaultName(it),
            TARGET_NOTE_NAME,
            shouldCreateVaultDir = false,
          )

        targetNote
      }
    return targetNotes
  }

  data class TestData(
    val workspaceDir: Directory,
    val originNote: LinkedTestNote,
    val targetNotes: List<LinkedTestNote>,
  ) {
    val allNotes = targetNotes.plus(originNote)

    fun sanityCheckOrigin() {
      originNote.expectedResolvedOutgoing shouldHaveSize 1

      originNote.expectedResolvedOutgoing.values
        .single()
        .to shouldHaveSize targetNotes.size
    }
  }
}
