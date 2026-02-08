package com.thorg.core.kernel.internalApi.vsc

/**
 * Interface for echo detection in markdown synchronization.
 *
 * An "echo" is when the same content is received back from the other editor
 * (native or webview) shortly after we sent it. This happens because:
 * 1. Native editor sends change to server
 * 2. Server writes to disk and sends SSE to webview
 * 3. Webview receives and updates (no user edit, just applying server change)
 * 4. If webview sends this back to server, it's an "echo" that should be dropped
 *
 * The cache tracks content hashes within a configurable time window (default 5 seconds)
 * to identify and suppress these echoes.
 */
interface MarkdownEchoCache {
    /**
     * Records that we are SENDING content TO a specific editor.
     *
     * Call this AFTER successfully writing to disk and BEFORE broadcasting via SSE.
     * The entry will expire after the configured echo window (default: 5 seconds).
     *
     * @param filePath Absolute path to the markdown file
     * @param contentHash Murmur3-128 hash of the content (markdown + frontmatterJson)
     * @param sentTo The editor we are SENDING to (the broadcast target)
     */
    fun recordOutgoing(filePath: String, contentHash: DocumentHash, sentTo: MarkdownChangeOrigin)

    /**
     * Checks if INCOMING content is an echo of something we sent to this editor.
     *
     * Call this when receiving an update from an editor. This checks if we recently
     * sent the same content TO that editor (meaning they're echoing it back).
     *
     * If it's an echo, the entry is consumed (removed) so that subsequent
     * identical user edits won't be incorrectly dropped.
     *
     * @param filePath Absolute path to the markdown file
     * @param contentHash Murmur3-128 hash of the content (markdown + frontmatterJson)
     * @param receivedFrom The editor we RECEIVED this from (to check if we sent to them)
     * @return true if this is an ECHO (should be dropped)
     * @return false if this is a GENUINE change (should be processed)
     */
    fun isIncomingEchoConsumesIfItIs(filePath: String, contentHash: DocumentHash, receivedFrom: MarkdownChangeOrigin): Boolean

    /** For testing: clear all entries */
    fun clear()
}
