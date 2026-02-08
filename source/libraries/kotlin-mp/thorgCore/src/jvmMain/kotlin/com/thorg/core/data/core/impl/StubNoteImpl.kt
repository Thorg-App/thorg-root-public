package com.thorg.core.data.core.impl

import com.asgard.core.file.File
import com.asgard.core.serialization.AsgardCompactSerializable
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.util.hash.murmur3.toMurmur3Hash128Bit
import com.thorg.core.data.core.AbstractNote
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.Vault
import com.thorg.core.noteName.NoteNameUtil
import kotlinx.serialization.Serializable
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * @Serializable is added not for production serialization, but for development purposes.
 * */
@Serializable
class StubNoteImpl private constructor(
  override val noteNameLowercase: String,
  override val vault: Vault,
) : AbstractNote(),
  AsgardCompactSerializable {
  var _id: String? = null

  companion object {
    fun create(
      noteNameLowercase: String,
      vault: Vault,
      noteSupportProviders: NoteSupportProviders,
    ): Note {
      val note = StubNoteImpl(noteNameLowercase, vault)

      note.setNoteSupportProviders(noteSupportProviders)

      return note
    }
  }

  /** Stubs do not have content. Hence, we can return empty string. */
  override fun markdownContentRaw(): String = ""

  override fun setMarkdownContentRawInMemory(content: String) {
    // Do nothing as stub notes do not have content.
  }

  override fun toString(): String = "$noteNameLowercase (stub)"

  override val isStub: Boolean
    get() = true

  /**
   * Returns the [[noteNameLowercase]] as [[noteNameOriginalCase]] for stub note
   * as stub notes do not actually have an original name as they do not exist.
   *
   * As we are case-insensitive when figuring out hierarchies. Deeming as acceptable
   * to return [[noteNameLowercase]] as [[noteNameOriginalCase]]. Let's say if we have
   * the following notes:
   * ```
   * H1
   * H1.h2.h3
   * h1.H2.b3
   * ```
   *
   * In this case we would have a single stub note to represent `h1.h2`. And seems like
   * reasonable simplification to lowercase the name of the stub note.
   * */
  override val noteNameOriginalCase: String
    get() = noteNameLowercase

  override val fullFilePathStr: String
    get() = filePath.absoluteNormalizedPathStr

  override val parentNoteNameLowercase: String? by lazy {
    NoteNameUtil.generateParentNoteName(noteNameLowercase)
  }
  override val id: String
    get() {
      // Compute the id of stub note as it's needed to not slow down the
      // initialisation of the app.
      if (_id == null) {
        // [sha256-vs-Murmur3-benchmark](thorg://notes/2v4enz5r7aukrm2jtmn9wqz)
        _id = noteNameLowercase.toMurmur3Hash128Bit().toHexStringWithPrefix("stub.")
      }

      return _id!!
    }
  override val title: String
    get() = NoteNameUtil.extractLastPartOfNoteName(noteNameLowercase)
  override val description: String
    get() = ""

  /**
   * We can revisit what makes sense for stub last updated time.
   *
   * For now, we return 0, as I presume we will want to filter out stubs for most of the queries. */
  override suspend fun updatedMillis(): Long = 0

  /** Stub notes do not have a real file, so no OS modification time.
   *  Return 0 similar to updatedMillis. */
  override suspend fun osUpdatedMillis(): Long = 0

  override val fileName: String
    get() = "$noteNameOriginalCase.md"
  override val file: File
    get() = TODO("Not yet implemented")
  override val frontMatter: FrontMatter
    get() = FrontMatter.empty()
  override val noteEntireTextRaw: String
    get() = TODO("Entire text is Not yet implemented for a stub, and is not envisioned to be needed yet.")

  override val docId: ThorgDocNoteId
    get() = TODO("Not yet implemented")

  override fun toCompactJson(): String =
    StubCompactSerializable(
      noteNameLowercase = noteNameLowercase,
      vaultName = vault.name,
    ).toJson()
}

@Serializable
private data class StubCompactSerializable(
  val noteNameLowercase: String,
  val vaultName: String,
  val isStub: Boolean = true,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
