package com.thorg.core.data.core

import com.asgard.core.data.value.Val
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.data.context.data.Context
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinks
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinks
import com.thorg.core.noteName.NoteNameUtil
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** This class is added primarily for [[toString]] method as mocked notes
 *  do not contain toString do not show the mocked fields under debugger view. */
class FakeNote(
  override val noteNameOriginalCase: String,
  override val vault: Vault,
  override val isStub: Boolean = false,
  override val title: String = "Fake Title",
  override val description: String = "Fake Description",
) : Note {
  override suspend fun children(): List<Note> {
    TODO("Not yet implemented")
  }

  override suspend fun parents(): List<Note> {
    TODO("Not yet implemented")
  }

  override suspend fun outgoingLinks(): OutgoingLinks {
    TODO("Not yet implemented")
  }

  override suspend fun incomingBacklinks(): IncomingBacklinks {
    TODO("Not yet implemented")
  }

  override fun markdownContentRaw(): String {
    TODO("Not yet implemented")
  }

  override fun setMarkdownContentRawInMemory(content: String) {
    TODO("Not yet implemented")
  }

  override suspend fun lastVisitedMillis(): Long {
    TODO("Not yet implemented")
  }

  override val fullyQualifiedNameLowercase: String
    get() = TODO("Not yet implemented")

  override fun toString(): String {
    val isStubStr = if (isStub) "stub" else "non-stub"
    return "$noteNameOriginalCase ($isStubStr)"
  }

  override val noteNameLowercase: String
    get() = noteNameOriginalCase.lowercase()

  override val fullFilePathStr: String
    get() = filePath.absoluteNormalizedPathStr

  override val parentNoteNameLowercase: String?
    get() = NoteNameUtil.generateParentNoteName(noteNameLowercase)

  override val id: String
    get() = "mock_id_${filePath.absoluteNormalizedPathStr}"


  override suspend fun updatedMillis(): Long = TODO("Not yet implemented")

  override suspend fun osUpdatedMillis(): Long = TODO("Not yet implemented")

  override val fileName: String
    get() = "$noteNameOriginalCase.md"
  override val file: File
    get() = TODO("Not yet implemented")

  override val filePath: FilePath
    get() = vault.directory.resolve(fileName).path

  override val frontMatter: FrontMatter
    get() = TODO("Not yet implemented")
  override val noteEntireTextRaw: String
    get() = TODO("Not yet implemented")

  override fun context(): Context {
    TODO("Not yet implemented")
  }

  override fun toVal(description: String?): Val {
    TODO("Not yet implemented")
  }

  override val docId: ThorgDocNoteId
    get() = TODO("Not yet implemented")
}
