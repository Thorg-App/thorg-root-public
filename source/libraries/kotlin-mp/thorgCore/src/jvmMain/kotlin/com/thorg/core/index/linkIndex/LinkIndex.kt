package com.thorg.core.index.linkIndex

import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinks
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinks
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex

interface LinkIndex {
  suspend fun getOutgoingLinks(note: Note): OutgoingLinks

  suspend fun getIncomingBacklinks(note: Note): IncomingBacklinks

  companion object {
    fun standard(
      linkIndexBundle: LinkIndexBundle,
      outFactory: OutFactory,
    ): LinkIndex =
      LinkIndexImpl(
        outgoingLinksIndex = linkIndexBundle.outgoingLinksIndex,
        incomingBacklinksIndex = linkIndexBundle.incomingBacklinksIndex,
        outFactory = outFactory,
      )
  }
}

private class LinkIndexImpl(
  private val outgoingLinksIndex: OutgoingLinksIndex,
  private val incomingBacklinksIndex: IncomingBacklinksIndex,
  private val outFactory: OutFactory,
) : LinkIndex {
  override suspend fun getOutgoingLinks(note: Note): OutgoingLinks = outgoingLinksIndex.getOutgoingLinks(note)

  override suspend fun getIncomingBacklinks(note: Note): IncomingBacklinks =
    IncomingBacklinks(incomingBacklinksIndex.getBacklinksTargeting(note))
}
