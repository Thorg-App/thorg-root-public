package com.asgard.core.encoding

import java.util.Base64

/**
 * Encodes and decodes strings using Base64URL format (RFC 4648 Section 5).
 *
 * Uses URL-safe alphabet (- and _ instead of + and /) without padding.
 * Suitable for filesystem-safe identifiers.
 */
object AsgardBase64UrlEncoder {
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun encode(input: String): String =
        encoder.encodeToString(input.toByteArray(Charsets.UTF_8))

    fun decode(encoded: String): String =
        String(decoder.decode(encoded), Charsets.UTF_8)
}
