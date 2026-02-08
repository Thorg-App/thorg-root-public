package com.thorg.core.graph.apiPrep.data

import com.thorg.core.data.core.NoteId

/**
 * Minimal note preview data for graph visualization.
 * Contains only essential information needed for graph display.
 */
data class NoteInGraphPreview(
  val id: NoteId,
  val title: String,
)
