package com.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.graph.apiPrep.data.GraphNode
import com.thorg.thorg.serverInterface.data.reply.graph.NoteInGraphPreviewReply
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API reply representation of a graph node.
 */
@Serializable
@Serdeable
data class GraphApiNodeReply(
  val id: String,
  val noteInGraphPreview: NoteInGraphPreviewReply,
  /** Will be 0 when we are at origin. Origin in this context is one of the starting
   *  nodes of the traversal. */
  val distanceFromClosestOrigin: Int,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun fromGraphApiNode(node: GraphNode): GraphApiNodeReply =
      GraphApiNodeReply(
        id = node.id,
        noteInGraphPreview = NoteInGraphPreviewReply.fromNoteInGraphPreview(node.notePreview),
        distanceFromClosestOrigin = node.distanceFromClosestOrigin,
      )
  }
}

/** Origin means that it was requested during the graph request. */
fun GraphApiNodeReply.isOrigin(): Boolean = distanceFromClosestOrigin == 0
