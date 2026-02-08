package com.thorg.testsetup.linkIndex

import com.asgard.testTools.TestPathMakerV2
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.testsetup.extensions.createVault
import io.kotest.common.runBlocking

class LinkTestNoteFactory(
  val workspaceDir: DirectoryWorkspace,
  val preCreatedVaultNames: List<String>,
) {
  var fileChangesEventEmitter: ManualFileChangesEventEmitter? = null

  companion object {
    fun standard(
      workspaceDirInput: DirectoryWorkspace? = null,
      vaultNamesToPrecreate: List<String> = emptyList(),
    ): LinkTestNoteFactory =
      runBlocking {
        var workspaceDir = workspaceDirInput
        if (workspaceDir == null) {
          workspaceDir =
            DirectoryWorkspace.standard(TestPathMakerV2.instance().getBrandNewFolderInTmpDir("workspace", mkdirs = true))
        }

        vaultNamesToPrecreate.forEach {
          workspaceDir.createVault(it)
        }

        LinkTestNoteFactory(workspaceDir, vaultNamesToPrecreate)
      }
  }

  fun newTestNote(
    noteName: String,
    vaultName: String? = null,
    shouldCreateVaultDir: Boolean = false,
    markdownContent: String = "",
  ): LinkedTestNote =
    runBlocking {
      val actualVaultName = vaultName ?: preCreatedVaultNames.first()

      val note =
        LinkedTestNote.newNote(
          workspaceDir,
          actualVaultName,
          noteName,
          shouldCreateVaultDir = shouldCreateVaultDir,
          fileChangesEventEmitter = fileChangesEventEmitter,
          initialMarkdownContent = markdownContent,
        )

      note
    }

  /**
   * When this is registered any [LinkedTestNote] created after registration, will
   * self emit file events on changes. This is to allow to test without having minimum
   * delay. */
  fun registerEventEmitter(fileChangesEventEmitter: ManualFileChangesEventEmitter) {
    this.fileChangesEventEmitter = fileChangesEventEmitter
  }
}
