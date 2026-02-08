package com.thorg.serverInterface.data.request

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.serverInterface.data.request.addOn.NoteNameTruncationRequestAddOn
import com.thorg.thorg.serverInterface.data.reply.PreviewConversionRequest
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Introspected
@Serdeable
data class LookupApiRequest(
  val lookupString: String,
  val maxResultCount: Int? = null,
  override var noteNameTruncationMaxLength: Int? = null,
  val updateDateFilter: DateFilterApiRequest? = null,
) : NoteNameTruncationRequestAddOn,
  AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toUILookupRequest(): LookupRequestUI =
    LookupRequestUI(
      lookupString = this.lookupString,
      maxResultCount = this.maxResultCount,
      updateDateFilter = this.updateDateFilter?.toUIDateFilter(),
    )
}

fun LookupApiRequest.toPreviewConversionRequest(): PreviewConversionRequest =
  PreviewConversionRequest(
    lengthForNoteNameTruncation = toNameTruncationSize(),
  )
