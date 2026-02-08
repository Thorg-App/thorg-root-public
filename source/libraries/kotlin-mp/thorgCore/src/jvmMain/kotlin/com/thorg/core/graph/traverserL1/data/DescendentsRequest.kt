package com.thorg.core.graph.traverserL1.data

data class DescendentsRequest(
  val startingNoteId: String,
  val includeSelf: Boolean = false,
  /**
   * While setting this value to false will filter out the stubs from the response,
   * having this value as false DOES NOT prevent traversing over the stubs to
   * find real notes under stubs. */
  val includeStubs: Boolean = false,
)
