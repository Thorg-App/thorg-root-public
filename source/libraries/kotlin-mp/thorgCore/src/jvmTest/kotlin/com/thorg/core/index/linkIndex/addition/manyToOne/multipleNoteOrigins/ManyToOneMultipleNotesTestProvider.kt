package com.thorg.core.index.linkIndex.addition.manyToOne.multipleNoteOrigins

import com.asgard.testTools.TestPathMakerV2
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.markdown.parse.data.ParsedNoteLink.Type
import com.thorg.testsetup.extensions.createVault
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import com.thorg.testsetup.linkIndex.LinkedTestNote

class ManyToOneMultipleNotesTestProvider(
  val workspaceDir: DirectoryWorkspace,
  val howManyOriginNotes: Int,
) {
  companion object {
    val TARGET_VAULT_NAME = "target-vault"

    suspend fun standard(howManyOriginNotes: Int): ManyToOneMultipleNotesTestProvider {
      val workspaceDir =
        DirectoryWorkspace.standard(
          TestPathMakerV2.instance().getBrandNewFolderInTmpDir("workspace", mkdirs = true),
        )

      preCreateExpectedVaults(workspaceDir, howManyOriginNotes)

      return ManyToOneMultipleNotesTestProvider(workspaceDir, howManyOriginNotes)
    }

    fun preCreateExpectedVaults(
      workspaceDir: DirectoryWorkspace,
      howManyOriginNotes: Int,
    ) {
      workspaceDir.createVault(TARGET_VAULT_NAME)

      (1..howManyOriginNotes).forEach {
        workspaceDir.createVault(originVaultName(it))
      }
    }

    fun originVaultName(i: Int): String = "origin-vault-$i"
  }

  suspend fun writeTestDataToFileSystem(): TestData {
    val targetNote = createTargetNote()
    val originNotes = createOriginNotes()

    // Each origin note links to the target note
    originNotes.forEach { originNote ->
      originNote.addResolvedVaultLessLinkTo(targetNote, Type.WIKI)
    }

    return TestData(originNotes, targetNote, workspaceDir)
  }

  private suspend fun createTargetNote(): LinkedTestNote =
    LinkedTestNote.newNote(
      workspaceDir,
      TARGET_VAULT_NAME,
      "target-note",
      shouldCreateVaultDir = false,
    )

  private suspend fun createOriginNotes(): List<LinkedTestNote> =
    (1..howManyOriginNotes).map { i ->
      LinkedTestNote.newNote(
        workspaceDir,
        originVaultName(i),
        "origin-note",
        shouldCreateVaultDir = false,
      )
    }

  data class TestData(
    val originNotes: List<LinkedTestNote>,
    val targetNote: LinkedTestNote,
    val workspaceDir: DirectoryWorkspace,
  ) {
    suspend fun emitModifiedEventsToKernel(kernel: ThorgKernelForTests) {
      kernel.fileChangesEventEmitter.emitFilesModified(
        allNotes.map { it.file.path },
      )
    }

    val allNotes: List<LinkedTestNote> = originNotes.plus(targetNote)
  }
}
