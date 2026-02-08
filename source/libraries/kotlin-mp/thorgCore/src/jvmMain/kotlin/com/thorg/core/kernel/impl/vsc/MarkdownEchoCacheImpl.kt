package com.thorg.core.kernel.impl.vsc

import com.asgard.core.cache.CaffeineTtlCache
import com.asgard.core.cache.ThreadSafeTtlCache
import com.thorg.core.kernel.internalApi.vsc.MarkdownChangeOrigin
import com.thorg.core.kernel.internalApi.vsc.MarkdownEchoCache
import com.thorg.core.kernel.internalApi.vsc.DocumentHash
import com.thorg.core.kernel.internalApi.vsc.MarkdownEchoDuration
import kotlinx.coroutines.runBlocking

/**
 * Implementation of [MarkdownEchoCache] using [ThreadSafeTtlCache].
 *
 * Uses a time-based expiration cache where entries expire after the configured
 * echo duration.
 *
 * Cache key includes the TARGET editor to correctly distinguish:
 * - "I sent X to Webview" vs "I sent X to NativeEditor"
 *
 * This prevents false positives where editor A sends X, then editor B
 * coincidentally makes the same edit - we only drop if the SAME editor echoes.
 *
 * Content hash algorithm: Murmur3-128 (fast, thread-safe, negligible collision probability).
 *
 * NOTE: Uses runBlocking internally because MarkdownEchoCache interface is non-suspend.
 * The underlying ThreadSafeTtlCache operations are fast (in-memory), so blocking is acceptable.
 *
 * @AnchorPoint("anchor_point.E2sfFNnYgCEpmONMsRemorNi.E")
 */
class MarkdownEchoCacheImpl(
    echoDuration: MarkdownEchoDuration = MarkdownEchoDuration.DEFAULT,
) : MarkdownEchoCache {

    /**
     * Cache key combining file path, content hash, AND target editor.
     *
     * WHY include sentTo: To distinguish "sent to Webview" from "sent to Native".
     * This prevents incorrectly dropping genuine edits from a different editor.
     */
    private data class EchoCacheKey(
        val filePath: String,
        val contentHash: DocumentHash,
        val sentTo: MarkdownChangeOrigin,
    )

    private val cache: ThreadSafeTtlCache<EchoCacheKey, Unit> = CaffeineTtlCache(echoDuration.duration)

    override fun recordOutgoing(filePath: String, contentHash: DocumentHash, sentTo: MarkdownChangeOrigin) {
        val key = EchoCacheKey(filePath, contentHash, sentTo)
        runBlocking { cache.put(key, Unit) }
    }

    override fun isIncomingEchoConsumesIfItIs(filePath: String, contentHash: DocumentHash, receivedFrom: MarkdownChangeOrigin): Boolean {
        // Check if we recently sent this content TO the editor that's now sending to us
        val key = EchoCacheKey(filePath, contentHash, receivedFrom)
        return runBlocking {
            val isEcho = cache.getIfPresent(key) != null
            if (isEcho) {
                // Consume the entry so subsequent identical user edits aren't dropped
                // @AnchorPoint("ap.rQUo2MuALu4wgvIiWds5v6Ra.E")
                cache.invalidate(key)
            }
            isEcho
        }
    }

    override fun clear() = runBlocking { cache.invalidateAll() }
}
