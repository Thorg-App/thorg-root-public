package com.thorg.core.kernel.internalApi.vsc

/**
 * Value class wrapping the Murmur3-128 hash of document content.
 *
 * Used for echo detection in markdown synchronization to identify
 * when the same content is received back from an editor.
 */
@JvmInline
value class DocumentHash(val value: String)
