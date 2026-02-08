package com.thorg.core.index.linkIndex

import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.linkIndex.unresolved.UnresolvedLinksIndex

data class LinkIndexBundle(
  val outgoingLinksIndex: OutgoingLinksIndex,
  val incomingBacklinksIndex: IncomingBacklinksIndex,
  val unresolvedLinksIndex: UnresolvedLinksIndex,
)
