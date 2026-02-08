package com.thorg.core.data.core.impl

import com.asgard.core.serialization.AsgardCompactSerializable
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.data.core.*
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
class NoteImpl private constructor(
  override val vault: Vault,
  val shallowParsed: ShallowParsedData,
) : AbstractNote(),
  AsgardCompactSerializable {
  companion object {
    fun create(
      shallowParsed: ShallowParsedData,
      vault: Vault,
      noteSupportProviders: NoteSupportProviders,
    ): NoteImpl {
      val note = NoteImpl(vault, shallowParsed)

      note.setNoteSupportProviders(noteSupportProviders)

      return note
    }
  }

  override val docId: ThorgDocNoteId
    get() = ThorgDocNoteId.NoteDoc

  override fun markdownContentRaw(): String {
    // Using () to hint that this could be a longer operation than just returning a value.
    //
    // Although shallowParsed.markdownContentRaw is a value we use a function in note
    // interface to hint that the implementation could change to be file reader
    // in the future.
    return shallowParsed.markdownContentRaw
  }

  override fun setMarkdownContentRawInMemory(content: String) {
    shallowParsed.markdownContentRaw = content
  }

  override fun toString(): String = this.toCompactJson()

  @Transient
  override val frontMatter: FrontMatter = FrontMatter(shallowParsed.frontMatterMap)

  override val noteEntireTextRaw: String
    get() = shallowParsed.noteEntireTextRaw

  override val isStub: Boolean get() = false
  override val fileName: String
    get() = shallowParsed.fileNameWithExtension

  override val noteNameLowercase: String
    get() = shallowParsed.fileNameWithoutExtensionLowercase
  override val noteNameOriginalCase: String
    get() = shallowParsed.fileNameWithoutExtension
  override val fullFilePathStr: String
    get() = shallowParsed.fullFilePath
  override val parentNoteNameLowercase: String?
    get() = shallowParsed.parentNoteNameLowercase
  override val id: String
    get() = shallowParsed.fmId
  override val title: String
    get() {
      val frontmatterTitle = shallowParsed.fmTitle

      return frontmatterTitle ?: inferTitleFromNoteName()
    }

  private fun inferTitleFromNoteName(): String {
    // We can make this nicer in the future, for now will just default
    // to file name.
    // [Make Infer of Title Nicer than Just Note Name](thorg://notes/4weiq834iad14c9r58g6h9u)
    return shallowParsed.fileNameWithoutExtension
  }

  override val description: String
    get() = shallowParsed.fmDesc ?: ""
  override suspend fun updatedMillis(): Long = shallowParsed.osUpdatedMillis
  override suspend fun osUpdatedMillis(): Long = shallowParsed.osUpdatedMillis

  override fun toCompactJson(): String =
    NoteImplCompactJson(
      name = this.noteNameOriginalCase,
      title = this.title,
      id = this.id,
      vaultName = this.vault.name,
      lengthMarkdown = this.markdownContentRaw().length,
      lengthFrontMatter = this.shallowParsed.frontMatterRaw.length,
    ).toJson()
}

@Serializable
private class NoteImplCompactJson(
  val name: String,
  val title: String,
  val vaultName: String,
  val id: String,
  val lengthMarkdown: Int,
  val lengthFrontMatter: Int,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}