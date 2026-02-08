package com.thorg.core.index

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.util.system
import com.asgard.test.mock.Mocker
import com.thorg.core.data.core.FakeNote
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.impl.NoteImpl
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData
import com.thorg.core.noteName.NoteNameUtil
import com.thorg.core.testutil.TF
import com.thorg.testsetup.extensions.mock

class NoteTestUtil {
  companion object {
    val TEST_VAULT_NAME = "testVault"

    val singleTestNoteName = "note-writer.test.note"

    fun convertNoteNamesToMockNotes(noteNames: List<String>): MutableList<Note> {
      val noteObjectList = mutableListOf<Note>()

      noteNames.forEach { noteName ->
        val noteNameLowercase = noteName.lowercase()
        val isStub = NoteNameUtil.Companion.extractLastPartOfNoteName(noteNameLowercase).startsWith("s")

        val vaultMock = Mocker.Companion.mock<Vault>()
        val userDir = system().getPropertyOrThrow("user.dir")
        val mockVaultPath = filePath(userDir).resolveStrictlyPrefixed(TEST_VAULT_NAME)
        Mocker.Companion.every { vaultMock.directory } returns directory(mockVaultPath.absoluteNormalizedPathStr)

        noteObjectList.add(
          FakeNote(
            noteName,
            vaultMock,
            isStub,
          ),
        )
      }

      return noteObjectList
    }

    suspend fun createSingleTestNote(
      outFactory: OutFactory,
      pathToWorskspace: String,
      vaultFolderName: String,
      noteName: String,
      noteId: String,
    ): Note {
      val directoryPath = filePath(pathToWorskspace).resolveStrictlyPrefixed(vaultFolderName).absoluteNormalizedPathStr

      val testOsUpdatedMillis: Long = 7777777777

      val noteTitle = NoteNameUtil.extractDefaultTitle(noteName)

      val vault = TF.createVaultForTest(directory(directoryPath), outFactory)

      val frontMatterRaw =
        """
        ---
        title: "$noteTitle"
        id: $noteId
        ---
        """.trimIndent()

      val frontMatterMap =
        InternalYamlMap(
          mapOf(
            InternalYamlLiteral("title") to InternalYamlLiteral(noteTitle),
            InternalYamlLiteral("id") to InternalYamlLiteral(noteId),
          ),
        )

      val markdownContentRaw =
        """
        
        # Note
        
        This is a test note.
        
        ## This is a test header
        
        _We even can do italics!_
        """.trimIndent()

      val shallowParsed =
        ShallowParsedData(
          fileNameWithoutExtension = noteName,
          fileNameWithExtension = "$noteName.md",
          fullFilePath = filePath(directoryPath).resolveStrictlyPrefixed("$noteName.md").absoluteNormalizedPathStr,
          frontMatterRaw = frontMatterRaw,
          frontMatterMap = frontMatterMap,
          fmTitle = noteTitle,
          fmDesc = null,
          fmId = noteId,
          osUpdatedMillis = testOsUpdatedMillis,
          fileNameWithoutExtensionLowercase = noteName.lowercase(),
          parentNoteNameLowercase = NoteNameUtil.Companion.generateParentNoteName(noteName)?.lowercase(),
          noteEntireTextRaw = "$frontMatterRaw$markdownContentRaw",
          markdownContentRaw = markdownContentRaw,
        )
      return NoteImpl.Companion.create(
        vault = vault,
        shallowParsed = shallowParsed,
        noteSupportProviders = NoteSupportProviders.Companion.mock(true),
      )
    }

    fun getModifiedRawMarkdownForTestNote(): String =
      """
      
      # Modified Note
      ```
      Hey look, I'm a code block!
      ```
      
      This is a test note.
      
      ## This is a test header
      
      _We even can do italics!_
      """.trimIndent()
  }
}
