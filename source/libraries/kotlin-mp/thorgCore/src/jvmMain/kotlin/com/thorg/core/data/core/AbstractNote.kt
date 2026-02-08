package com.thorg.core.data.core

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.file
import com.thorg.core.data.context.ContextResolver
import com.thorg.core.data.context.data.Context
import com.thorg.core.index.linkIndex.LinkIndex
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinks
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinks
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.markdown.shallowParse.impl.FullyQualifiedNameUtil
import com.thorg.core.visitHistory.VisitHistoryCacheReader

abstract class AbstractNote : Note {
  lateinit var _noteSupportProviders: NoteSupportProviders
  private lateinit var contextResolver: ContextResolver

  /** note name index to power [[children]], [[parents]] functions. */
  private lateinit var noteNameIndex: NoteNameIndex
  private lateinit var linkIndex: LinkIndex

  private lateinit var visitHistoryCacheReader: VisitHistoryCacheReader

  override suspend fun children(): List<Note> = noteNameIndex.childrenOf(this)

  /** [[ThorgDocNoteId.NoteParents]] */
  override suspend fun parents(): List<Note> = noteNameIndex.parentsOf(this)


  /**
   * Returns the ancestor chain from rootmost ancestor to self (inclusive).
   * For a note like `grandparent.parent.child`, returns [grandparent, parent, child].
   */
  suspend fun ancestorsAndMe(): List<Note> = noteNameIndex.ancestorsAndMe(this)

  /**
   * Returns all descendants of the given note recursively.
   * Warning: Can be expensive for notes with many descendants.
   * Excludes self.
   */
  suspend fun descendants(): List<Note> = noteNameIndex.descendantsOf(this)

  override suspend fun lastVisitedMillis(): Long {
    val visitPairFromCache = visitHistoryCacheReader.getVisitPairFromCache(this.id)

    return if (visitPairFromCache != null) {
      // Use unfocusTimestampMillis as that represents when the visit ended.
      visitPairFromCache.unfocusTimestampMillis
    } else {
      // No visit history exists: return 0L (never visited)
      0L
    }
  }

  fun setNoteSupportProviders(noteSupportProviders: NoteSupportProviders) {
    this._noteSupportProviders = noteSupportProviders
    noteNameIndex = noteSupportProviders.noteNameIndex
    contextResolver = noteSupportProviders.contextResolver
    linkIndex = noteSupportProviders.linkIndex
    visitHistoryCacheReader = noteSupportProviders.visitHistoryCacheReader
  }

  override suspend fun outgoingLinks(): OutgoingLinks = linkIndex.getOutgoingLinks(this)

  override suspend fun incomingBacklinks(): IncomingBacklinks = linkIndex.getIncomingBacklinks(this)

  /**
   * This is placed at abstract note level as stub notes could also have context
   * if the resolution strategy that we have chosen is to get context from
   * all descendents. */
  override fun context(): Context = this.contextResolver.resolve(this)

  override val filePath: FilePath
    get() =
      this.vault.directory.path
        .resolveStrictlyPrefixed(this.fileName)

  override val file: File by lazy {
    file(filePath)
  }

  override val fullyQualifiedNameLowercase: String
    get() =
      FullyQualifiedNameUtil.combine(
        vault.nameLowercase,
        this.noteNameLowercase,
      )

  override fun toString(): String = "Note(filePath=[$filePath], id=[$id])"

  override fun toVal(description: String?): Val =
    Val(
      description = description,
      value = this,
      valType = ValType.NOTE,
    )
}
