package com.thorg.core.index.linkIndex

import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.linkIndex.unresolved.UnresolvedLinksIndex
import io.kotest.matchers.maps.shouldBeEmpty

suspend fun UnresolvedLinksIndex.shouldBeEmpty() {
  this.toMap().shouldBeEmpty()
}

suspend fun IncomingBacklinksIndex.shouldBeEmtpy() {
  this.toMap().shouldBeEmpty()
}

suspend fun OutgoingLinksIndex.shouldBeEmtpy() {
  this.toMap().shouldBeEmpty()
}
