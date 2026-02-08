package com.thorg.core.graph.traverserL1.data

import com.thorg.core.data.core.Note

data class DescendentsResponse(
  /** Descendents sorted in DFS manner. */
  val descendentsDFS: List<Note>,
)
