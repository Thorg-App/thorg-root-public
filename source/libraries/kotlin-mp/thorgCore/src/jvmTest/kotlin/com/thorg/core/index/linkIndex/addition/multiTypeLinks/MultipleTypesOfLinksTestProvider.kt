package com.thorg.core.index.linkIndex.addition.multiTypeLinks

import com.asgard.testTools.TestPathMakerV2
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.testsetup.extensions.createVault
import com.thorg.testsetup.linkIndex.LinkedTestNote

/**
 * Test data provider for scenarios where a single target note is referenced by
 * multiple types of links (e.g., wiki-link and embed link) from a single origin note.
 *
 * Structure:
 * Workspace
 * ├── origin-vault/
 * │   └── origin-note.md  (contains [[target-note]] and ![[target-note]])
 * └── target-vault/
 * └── target-note.md
 */
class MultipleTypesOfLinksTestProvider(
  val workspaceDir: DirectoryWorkspace,
) {
  companion object {
    const val ORIGIN_VAULT_NAME = "origin-vault-multitype"
    const val TARGET_VAULT_NAME = "target-vault-multitype"
    const val ORIGIN_NOTE_NAME = "origin-note.multiple-links"
    const val TARGET_NOTE_NAME = "target-note"
    const val TARGET_TAG_NOTE_NAME = "tags.target-tag"

    /**
     * Creates a standard test setup for the multiple link types scenario.
     */
    suspend fun standard(): MultipleTypesOfLinksTestProvider {
      val workspaceDir =
        DirectoryWorkspace.standard(
          TestPathMakerV2.instance().getBrandNewFolderInTmpDir("ws-multitype-links", mkdirs = true),
        )

      preCreateExpectedVaults(workspaceDir)

      return MultipleTypesOfLinksTestProvider(workspaceDir)
    }

    /**
     * Pre-creates the vault directories required for this test setup.
     */
    suspend fun preCreateExpectedVaults(workspaceDir: DirectoryWorkspace) {
      workspaceDir.createVault(ORIGIN_VAULT_NAME)

      workspaceDir.createVault(TARGET_VAULT_NAME)
    }
  }

  /**
   * Creates the notes and writes them to the file system according to the test scenario.
   * The origin note will contain one wiki-link and one embed-link to the target note.
   */
  suspend fun writeTestDataToFileSystem(): TestData {
    val originNote =
      LinkedTestNote.newNote(
        workspaceDir = workspaceDir,
        vaultName = ORIGIN_VAULT_NAME,
        noteName = ORIGIN_NOTE_NAME,
        shouldCreateVaultDir = false,
      )

    val targetRegularNote =
      LinkedTestNote.newNote(
        workspaceDir = workspaceDir,
        vaultName = TARGET_VAULT_NAME,
        noteName = TARGET_NOTE_NAME,
        shouldCreateVaultDir = false,
      )

    val targetTagNote =
      LinkedTestNote.newNote(
        workspaceDir = workspaceDir,
        vaultName = TARGET_VAULT_NAME,
        noteName = TARGET_TAG_NOTE_NAME,
        shouldCreateVaultDir = false,
      )

    // Add a standard wiki-link [[target-note]]
    originNote.addResolvedVaultLessLinkTo(
      otherNote = targetRegularNote,
      typeOfLink = ParsedNoteLink.Type.WIKI,
    )

    // Add an embed link ![[target-note]]
    originNote.addResolvedVaultLessLinkTo(
      otherNote = targetRegularNote,
      typeOfLink = ParsedNoteLink.Type.EMBED,
    )

    // Add an embed link #target-tag
    originNote.addResolvedVaultLessLinkTo(
      otherNote = targetTagNote,
      typeOfLink = ParsedNoteLink.Type.TAG,
    )

    return TestData(originNote, targetRegularNote, targetTagNote, workspaceDir)
  }

  /**
   * Holds the test data notes and workspace directory for this scenario.
   */
  data class TestData(
    val originNote: LinkedTestNote,
    val targetNote: LinkedTestNote,
    val targetTagNote: LinkedTestNote,
    val workspaceDir: DirectoryWorkspace,
  ) {
    /**
     * A list of all notes involved in this test scenario.
     */
    val allNotes: List<LinkedTestNote> = listOf(originNote, targetNote, targetTagNote)
  }
}
