package com.thorg.thorg.serverInterface.data.reply.graph

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.graph.apiPrep.data.ApiReadyRelationship
import com.thorg.core.markdown.resolve.data.NamedRelationship
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API reply representation of a named relationship.
 * Enhanced version that includes detailed information about relationship notes.
 */
@Serializable
@Serdeable
data class NamedRelationshipReply(
  val relationshipName: String,
  val leaderRelationshipNoteId: String,
  val allRelationshipNoteIds: List<String>,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun fromApiReadyRelationship(apiReadyRel: ApiReadyRelationship): NamedRelationshipReply =
      NamedRelationshipReply(
        relationshipName = apiReadyRel.relationshipName,
        leaderRelationshipNoteId = apiReadyRel.leaderRelationshipNoteId,
        allRelationshipNoteIds = apiReadyRel.allRelationshipNoteIds,
      )

    @Deprecated("Use fromApiReadyRelationship instead", ReplaceWith("fromApiReadyRelationship"))
    fun fromNamedRelationship(namedRel: NamedRelationship): NamedRelationshipReply {
      // Extract the relationship name from the parsed link
      // Use alias if available, otherwise use note name
      val relationshipName = namedRel.parsedLink.alias ?: namedRel.parsedLink.noteNameLowercase

      return NamedRelationshipReply(
        relationshipName = relationshipName,
        leaderRelationshipNoteId = "",
        allRelationshipNoteIds = emptyList(),
      )
    }
  }
}
