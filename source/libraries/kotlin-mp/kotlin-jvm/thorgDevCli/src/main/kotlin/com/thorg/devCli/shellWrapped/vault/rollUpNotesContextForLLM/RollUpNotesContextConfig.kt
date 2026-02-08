package com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.directory

/**
 * Configuration for RollUpNotesContextForLlm tool.
 *
 * @property externalWorkspaceDir Workspace directory containing external vault
 * @property externalVaultDir External vault directory containing notes
 * @property outputFile Output file for rolled-up context
 */
data class RollUpNotesContextConfig(
  val externalWorkspaceDir: Directory,
  val externalVaultDir: Directory,
  val outputFile: File,
) {
  companion object {
    /**
     * Configures arguments and creates configuration.
     *
     * Requires THORG_ROOT environment variable to be set.
     *
     * @throws PrerequisiteNotMetException if THORG_ROOT is not set
     */
    fun configure(): RollUpNotesContextConfig {
      val thorgRoot =
        System.getenv("THORG_ROOT")
          ?: throw PrerequisiteNotMetException("THORG_ROOT environment variable not set")

      val thorgRootDir = directory(thorgRoot)

      val externalWorkspaceDir =
        thorgRootDir
          .resolveDirectory("dendron_notes_external")

      val externalVaultDir =
        externalWorkspaceDir
          .resolveDirectory("thorg-vault-external")

      val outputFile =
        thorgRootDir
          .resolveDirectory(".tmp")
          .resolveDirectory("thorg-public-notes-context-for-llm")
          .resolveDirectory("context")
          .resolve("all.md")

      return RollUpNotesContextConfig(
        externalWorkspaceDir = externalWorkspaceDir,
        externalVaultDir = externalVaultDir,
        outputFile = outputFile,
      )
    }
  }
}
