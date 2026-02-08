package com.thorg.serverInterface.data.request

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class ShutdownApiRequest(
  /**
   * Here just to lower the accidental chance of shutdown request call. */
  val areYouSureOfShutdown: Boolean,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
