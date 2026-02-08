package com.thorg.core.graph.traverserL1

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.traverserL1.data.DescendentsRequest
import com.thorg.core.graph.traverserL1.data.DescendentsResponse
import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest
import com.thorg.core.graph.traverserL1.data.GraphTraversalResult

/** [Traverser](thorg://notes/cd5q7innz43ehdl8iws7bee) */
@AnchorPoint("anchor_point.E35UMKpRZHRlE72EZaOHznMs")
interface TraverserL1 {
  /** TODO: refactor to usage to use [traverse] API and remove this method, or at least change
   *  implementation to use [traverse] */
  suspend fun descendents(descendentsRequest: DescendentsRequest): DescendentsResponse

  /** TODO: refactor to usage to use [traverse] API and remove this method, or at least change
   *  implementation to use [traverse] */
  suspend fun descendentsWithEmbeds(startingNoteId: NoteId): List<Note>

  /** TODO: refactor to usage to use [traverse] API and remove this method, or at least change
   *  implementation to use [traverse] */
  suspend fun descendentsWithEmbeds(note: Note): List<Note> = descendentsWithEmbeds(note.id)

  /** [traverse API in Traverser](thorg://notes/ifusl47dp6kj53vtwufc6n5) */
  @AnchorPoint("anchor_point.2ScNVh7ho2cOSJ4InHv2EV8j")
  suspend fun traverse(request: GraphNeighborhoodRequest): GraphTraversalResult
}
