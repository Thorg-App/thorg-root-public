package com.thorg.core.index.linkIndex.addition.manyToOne.singleNoteOrigin

import com.asgard.testTools.TestPathMakerV2
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.markdown.parse.data.ParsedNoteLink.Type
import com.thorg.testsetup.extensions.createVault
import com.thorg.testsetup.linkIndex.LinkedTestNote

/**
 * Test data provider for a scenario where a single origin note contains multiple
 * textual links that all point to the same single target note.
 *
 * Structure:
 * ```
 * Workspace
 * ├── origin-vault/
 * │   └── origin-note-many-links.md  (contains multiple links like [[target-note-single]])
 * └── target-vault/
 * └── target-note-single.md
 * ```
 */
class ManyToOneFromSingleNoteTestProvider(
  val workspaceDir: DirectoryWorkspace,
  val howManyLinks: Int,
) {
  companion object {
    const val ORIGIN_VAULT_NAME = "origin-vault"
    const val TARGET_VAULT_NAME = "target-vault"
    const val ORIGIN_NOTE_NAME = "origin-note-many-links"
    const val TARGET_NOTE_NAME = "target-note-single"

    /**
     * Creates a standard test setup for this scenario.
     *
     * @param howManyLinks The number of times the origin note should link to the target note.
     */
    suspend fun standard(howManyLinks: Int): ManyToOneFromSingleNoteTestProvider {
      require(howManyLinks >= 0) { "howManyLinks must be non-negative" }

      val workspaceDir =
        DirectoryWorkspace.standard(
          TestPathMakerV2.instance().getBrandNewFolderInTmpDir("ws-mto-single-origin", mkdirs = true),
        )

      preCreateExpectedVaults(workspaceDir)

      return ManyToOneFromSingleNoteTestProvider(workspaceDir, howManyLinks)
    }

    /**
     * Pre-creates the vault directories required for this test setup.
     */
    fun preCreateExpectedVaults(workspaceDir: DirectoryWorkspace) {
      workspaceDir.createVault(ORIGIN_VAULT_NAME)
      workspaceDir.createVault(TARGET_VAULT_NAME)
    }
  }

  /**
   * Creates the notes and writes them to the file system according to the test scenario.
   * The origin note will contain `howManyLinks` links to the target note.
   */
  suspend fun writeTestDataToFileSystem(): TestData {
    val originNote =
      LinkedTestNote.newNote(
        workspaceDir = workspaceDir,
        vaultName = ORIGIN_VAULT_NAME,
        noteName = ORIGIN_NOTE_NAME,
        shouldCreateVaultDir = false,
      )

    val targetNote =
      LinkedTestNote.newNote(
        workspaceDir = workspaceDir,
        vaultName = TARGET_VAULT_NAME,
        noteName = TARGET_NOTE_NAME,
        shouldCreateVaultDir = false,
      )

    // Add multiple links from the origin note to the target note.
    // Each call to addResolvedVaultLessLinkTo will:
    // 1. Append the link text "[[target-note-single]]" to the origin note's file.
    // 2. Update the expected outgoing links for originNote and expected incoming links for targetNote.
    // The LinkedTestNote's assertion logic correctly handles that while the link text appears
    // multiple times in the markdown, it resolves to a single logical link to the target.
    repeat(howManyLinks) {
      originNote.addResolvedVaultLessLinkTo(targetNote, Type.WIKI)
    }

    return TestData(originNote, targetNote, workspaceDir)
  }

  /**
   * Holds the test data notes and workspace directory for this scenario.
   */
  data class TestData(
    val originNote: LinkedTestNote,
    val targetNote: LinkedTestNote,
    val workspaceDir: DirectoryWorkspace,
  ) {
    /**
     * A list of all notes involved in this test scenario.
     */
    val allNotes: List<LinkedTestNote> = listOf(originNote, targetNote)
  }
}
