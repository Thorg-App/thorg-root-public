package com.asgard.core.exception

import com.asgard.AsgardEnvironment
import com.asgard.core.data.value.Val
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.serialization.kotlinxJsonSerializer
import kotlinx.serialization.Serializable

@Serializable
private class MessageFormat(
  val message: String,
  val values: Array<String>,
) : AsgardSerializable {
  override fun toJson(): String = kotlinxJsonSerializer.encodeToString(serializer(), this)
}

class ExceptionMessageUtil private constructor() {
  companion object {
    fun formatMessageAddingValuesInNonRelease(
      message: String,
      values: Array<out Val>,
    ): String =
      if (AsgardEnvironment.buildType.isNonRelease) {
        MessageFormat(message, values.map { it.toJson() }.toTypedArray()).toJson()
      } else {
        message
      }
  }
}
