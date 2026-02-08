package com.thorg.core.data.core

import com.thorg.core.data.context.ContextResolver
import com.thorg.core.index.linkIndex.LinkIndex
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.visitHistory.VisitHistoryCacheReader

/** Providers that support note functionality. */
class NoteSupportProviders(
  val noteNameIndex: NoteNameIndex,
  val contextResolver: ContextResolver,
  val linkIndex: LinkIndex,
  val visitHistoryCacheReader: VisitHistoryCacheReader,
) {
  // companion object to allow extension methods on the class.
  companion object {
    fun create(
      noteNameIndex: NoteNameIndex,
      otherProviders: NoteSupportProvidersWithoutNameIndex,
    ): NoteSupportProviders =
      NoteSupportProviders(
        noteNameIndex = noteNameIndex,
        contextResolver = otherProviders.contextResolver,
        linkIndex = otherProviders.linkIndex,
        visitHistoryCacheReader = otherProviders.visitHistoryCacheReader,
      )
  }
}

class NoteSupportProvidersWithoutNameIndex(
  val contextResolver: ContextResolver,
  val linkIndex: LinkIndex,
  val visitHistoryCacheReader: VisitHistoryCacheReader,
) {
  // companion object to allow extension methods on the class.
  companion object
}
