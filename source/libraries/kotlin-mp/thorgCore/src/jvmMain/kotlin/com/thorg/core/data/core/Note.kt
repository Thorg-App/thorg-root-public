package com.thorg.core.data.core

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.serialization.yaml.YamlMapper
import com.thorg.core.data.ExternallyDocumented
import com.thorg.core.data.context.data.Context
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinks
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinks
import kotlinx.serialization.Serializable
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * [Note](thorg://notes/vsp3s9n8xjmxrml2o9fofx9)
 *
 * A note is a markdown file with YAML FrontMatter interface. This class is meant to be an in-memory representation of a note.
 * But, it is not guaranteed that an implementing object exactly matches a note file on disk. Modifying an InMemoryNote
 * is not expected to directly modify any file on the disk.
 * See [Note Representation Disk Vs Memory](thorg://notes/u3no3jc34qft0rd5byp9p6p)
 *
 * As of now all implementation of this interface should derive from AbstractNote.
 *
 * */
@Serializable
@AnchorPoint("anchor_point.OiA9c4mngBvB7NqX96WlHtHK")
sealed interface Note : ExternallyDocumented {
  /**
   * Get all notes that are deemed children of this note.
   *
   * This method can be called after [[EventType.HierarchyIsReady]]
   * event is emitted.
   *
   * Children of the note can come from another vault and can have duplicate note naming.
   * For example when we can have the following notes:
   * - a1(vault1)
   * - a1.a2(vault1)
   * - a1.a2(vault2)
   *
   * Then: a1 will have 2 children: a1.a2(vault1) and a1.a2(vault2)
   *
   * Relevant doc:
   * - [[ThorgDocNoteId.NoteChildren]]
   *  */
  suspend fun children(): List<Note>

  /**
   * Get all notes that are deemed parent of this note.
   *
   * This method can be called after [[EventType.HierarchyIsReady]]
   * event is emitted.
   *
   * A note can have multiple parents in multi vault scenario. For example when we have notes:
   * - a1(vault1)
   * - a1(vault2)
   * - a1.a2(vault1)
   *
   * Then a1.a2(vault1) will have 2 parents: a1(vault1) and a1(vault2)
   *
   * Relevant doc:
   * - [[ThorgDocNoteId.NoteParents]]
   * */
  suspend fun parents(): List<Note>

  suspend fun outgoingLinks(): OutgoingLinks

  suspend fun incomingBacklinks(): IncomingBacklinks

  /** Get the note raw markdown content (without front matter). */
  fun markdownContentRaw(): String

  /** Set's the Markdown content in memory only WITHOUT writing to file. */
  fun setMarkdownContentRawInMemory(content: String)

  /**
   * Millis since epoch when this note was last visited.
   *
   * Returns 0L when no visit history exists (never visited). */
  suspend fun lastVisitedMillis(): Long

  /**
   * [Fully Qualified Note Name](thorg://notes/bciwunu0tizpfjz7y661o1l) */
  val fullyQualifiedNameLowercase: String

  /**
   * Relevant Doc:
   * - [[ThorgDocNoteId.NoteStub]] */
  val isStub: Boolean

  /** Note file name without extension. Lowercase.
   *
   *  Relevant Doc:
   *  - [[ThorgDocNoteId.NoteName]]
   *  */
  val noteNameLowercase: String

  /** Note file name without extension. Original case.
   *
   *  Relevant Doc:
   *  - [[ThorgDocNoteId.NoteName]]
   *  */
  val noteNameOriginalCase: String

  /**
   * For a real note, this value must be non-null, and point to an existing file.
   *
   * For a stub note, this value is potential placement for the stub within one
   * of the vaults.
   */
  val fullFilePathStr: String

  /**
   *  Parent note name lowercase.
   *
   *  When its top level note then it doesn't have a parent note.
   *
   *  Note this is a bit different from Dendron's philosophy. In Dendron
   *  every note is a child of root note in the vault. Although configuration
   *  from root.md note should cascade down. I don't think it makes sense to
   *  deem every note as a child of root note as the hierarchies within the vault
   *  can be completely independent of each other.
   *
   *  Example:
   *  - h1.h2.h3 -> h1.h2
   *  - h1 -> null
   *  */
  val parentNoteNameLowercase: String?

  /** Note id. Meant to be globally unique */
  val id: NoteId

  /** [Note Title](thorg://notes/zrn3y41yp4v0gm45p4cajh1) */
  val title: String

  val description: String

  /** Vault that this note is in. */
  val vault: Vault

  val hasParent: Boolean get() = parentNoteNameLowercase != null

  /** When was the note last updated/aka last modified time, in millis since epoch. */
  suspend fun updatedMillis(): Long

  /** OS filesystem last modified time, in millis since epoch.
   *
   *  This is the actual file modification time from the filesystem,
   *  distinct from [[updatedMillis]] which comes from front-matter.
   *  Used for incremental re-indexing. */
  suspend fun osUpdatedMillis(): Long

  /**
   * File name.
   * (File name is not file path, this does not contain the folder of the file)*/
  val fileName: String

  val file: File

  /**
   *  Path to the note.
   *
   *  In case of the stub this path will be in a single vault where stub
   *  currently "lives"
   *  */
  val filePath: FilePath

  val frontMatter: FrontMatter

  /** Gets entire text of the note (Markdown and FrontMatter) from MEMORY not from the file system. */
  val noteEntireTextRaw: String

  fun context(): Context

  fun toVal(description: String? = null): Val
}

/**
 * [Relationship Note](thorg://notes/ombucbrxmuadkde7egquo4b)
 *
 * Special type of notes that start with `rel` they are aimed to be treated differently.
 * */
@AnchorPoint("anchor_point.sgNHFWQ1RGeMH7nZPvCkTM0Q.E")
fun Note.isRelationshipNote(): Boolean = this.noteNameOriginalCase.startsWith("rel.")

fun Note.isTag(): Boolean = this.noteNameOriginalCase.startsWith("tags.")
