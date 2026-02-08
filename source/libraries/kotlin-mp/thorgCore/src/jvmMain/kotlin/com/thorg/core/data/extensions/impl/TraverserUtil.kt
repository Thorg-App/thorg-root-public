package com.thorg.core.data.extensions.impl

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId

object TraverserUtil {
  suspend fun collectDescendentIdsIncludingSelf(currentRoot: Note): Set<NoteId> {
    val mutableSet = mutableSetOf<NoteId>()

    collectDescendentsImpl(currentRoot, mutableSet)

    return mutableSet
  }

  private suspend fun collectDescendentsImpl(
    currentRoot: Note,
    mutableSet: MutableSet<NoteId>,
  ) {
    mutableSet.add(currentRoot.id)

    currentRoot.children().forEach { child ->
      collectDescendentsImpl(child, mutableSet)
    }
  }
}
