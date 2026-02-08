package com.thorg.testsetup.extensions

import com.thorg.core.index.linkIndex.outgoing.OutgoingLinks

suspend fun OutgoingLinks.shouldPointToOneNoteWithId(id: String) {
  val resolved = this.resolved

  if (resolved.size != 1) {
    throw AssertionError("Expected one link, but got resolved size=[${resolved.size}] links=[$this]")
  }

  val targets = resolved.single().directTargets

  if (targets.size() != 1) {
    throw AssertionError(
      "Expected one direct target, but got size=[${targets.size()}] links=[$this]",
    )
  }

  if (targets.ids().first() != id) {
    throw AssertionError(
      "Expected note with id=[$id], but got id=[${targets.ids().first()}] links=[$this]",
    )
  }
}
