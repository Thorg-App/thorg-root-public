package com.thorg.serverInterface.data.request

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.serverInterface.data.request.addOn.NoteNameTruncationRequestAddOn
import com.thorg.thorg.serverInterface.data.reply.PreviewConversionRequest
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * [SearchRequest](thorg://notes/lyuooprjie8i95ru4rocz4g)
 *  */
@Serializable
@AnchorPoint("anchor_point.BjgTocvKq7EQ8sC4lCUK5r51")
@Serdeable
data class SearchApiRequest(
  var searchString: String,
  var fuzzinessLevel: Int = 0,
  var maxResultCount: Int? = null,
  var inSubtreeNameFilter: String? = null,
  override val noteNameTruncationMaxLength: Int? = null,
  val updateDateFilter: DateFilterApiRequest? = null,
  val visitedDateFilter: DateFilterApiRequest? = null,
) : NoteNameTruncationRequestAddOn,
  AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toSimpleSearchRequest(): SimpleSearchRequestUI =
    SimpleSearchRequestUI(
      searchString = searchString,
      fuzzinessLevel = fuzzinessLevel,
      maxResultCount = maxResultCount,
      updateDateFilter = updateDateFilter?.toUIDateFilter(),
      visitedDateFilter = visitedDateFilter?.toUIDateFilter(),
      inSubtreeNameFilter = inSubtreeNameFilter,
    )
}

fun SearchApiRequest.toPreviewConversionRequest(): PreviewConversionRequest =
  PreviewConversionRequest(
    lengthForNoteNameTruncation = this.toNameTruncationSize(),
  )
