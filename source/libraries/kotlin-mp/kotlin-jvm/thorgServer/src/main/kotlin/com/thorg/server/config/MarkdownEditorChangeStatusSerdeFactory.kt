package com.thorg.server.config

import com.thorg.core.shared.vsc.NativeEditorChangeStatus
import com.thorg.core.shared.vsc.WebviewEditorChangeStatus
import io.micronaut.context.annotation.Factory
import io.micronaut.core.type.Argument
import io.micronaut.serde.Decoder
import io.micronaut.serde.Deserializer
import io.micronaut.serde.Encoder
import io.micronaut.serde.Serde
import io.micronaut.serde.Serializer
import jakarta.inject.Singleton

/**
 * Factory providing custom Serde for editor change status enums.
 *
 * Serializes enum values to lowercase snake_case wire format:
 * - PROCESSED -> "processed"
 * - DROPPED_AS_ECHO -> "dropped_as_echo"
 * - etc.
 *
 * This is needed because:
 * 1. The enums are in commonMain (for JS export) and cannot have Jackson/Micronaut annotations
 * 2. kotlinx @SerialName is not read by Micronaut Serde
 */
@Factory
class MarkdownEditorChangeStatusSerdeFactory {

    @Singleton
    fun nativeEditorChangeStatusSerde(): Serde<NativeEditorChangeStatus> =
        NativeEditorChangeStatusSerde

    @Singleton
    fun webviewEditorChangeStatusSerde(): Serde<WebviewEditorChangeStatus> =
        WebviewEditorChangeStatusSerde

    private object NativeEditorChangeStatusSerde : Serde<NativeEditorChangeStatus> {

        private val wireValueToEnum: Map<String, NativeEditorChangeStatus> = mapOf(
            "processed" to NativeEditorChangeStatus.PROCESSED,
            "dropped_as_echo" to NativeEditorChangeStatus.DROPPED_AS_ECHO,
            "validation_error" to NativeEditorChangeStatus.VALIDATION_ERROR,
            "malformed" to NativeEditorChangeStatus.MALFORMED,
            "frontmatter_not_present" to NativeEditorChangeStatus.FRONTMATTER_NOT_PRESENT,
            "frontmatter_missing_id" to NativeEditorChangeStatus.FRONTMATTER_MISSING_ID,
        )

        private val enumToWireValue: Map<NativeEditorChangeStatus, String> =
            wireValueToEnum.entries.associate { (k, v) -> v to k }

        override fun serialize(
            encoder: Encoder,
            context: Serializer.EncoderContext,
            type: Argument<out NativeEditorChangeStatus>,
            value: NativeEditorChangeStatus,
        ) {
            val wireValue = enumToWireValue[value]
                ?: error("Unmapped NativeEditorChangeStatus: $value")
            encoder.encodeString(wireValue)
        }

        override fun deserialize(
            decoder: Decoder,
            context: Deserializer.DecoderContext,
            type: Argument<in NativeEditorChangeStatus>,
        ): NativeEditorChangeStatus {
            val wireValue = decoder.decodeString()
            return wireValueToEnum[wireValue]
                ?: throw IllegalArgumentException("Unknown NativeEditorChangeStatus wire value: $wireValue")
        }
    }

    private object WebviewEditorChangeStatusSerde : Serde<WebviewEditorChangeStatus> {

        private val wireValueToEnum: Map<String, WebviewEditorChangeStatus> = mapOf(
            "processed" to WebviewEditorChangeStatus.PROCESSED,
            "dropped_as_echo" to WebviewEditorChangeStatus.DROPPED_AS_ECHO,
            "validation_error" to WebviewEditorChangeStatus.VALIDATION_ERROR,
        )

        private val enumToWireValue: Map<WebviewEditorChangeStatus, String> =
            wireValueToEnum.entries.associate { (k, v) -> v to k }

        override fun serialize(
            encoder: Encoder,
            context: Serializer.EncoderContext,
            type: Argument<out WebviewEditorChangeStatus>,
            value: WebviewEditorChangeStatus,
        ) {
            val wireValue = enumToWireValue[value]
                ?: error("Unmapped WebviewEditorChangeStatus: $value")
            encoder.encodeString(wireValue)
        }

        override fun deserialize(
            decoder: Decoder,
            context: Deserializer.DecoderContext,
            type: Argument<in WebviewEditorChangeStatus>,
        ): WebviewEditorChangeStatus {
            val wireValue = decoder.decodeString()
            return wireValueToEnum[wireValue]
                ?: throw IllegalArgumentException("Unknown WebviewEditorChangeStatus wire value: $wireValue")
        }
    }
}
