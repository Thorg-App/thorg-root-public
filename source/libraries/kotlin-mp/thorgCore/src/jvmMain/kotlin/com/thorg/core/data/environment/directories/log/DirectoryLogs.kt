package com.thorg.core.data.environment.directories.log

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.DirectoryImpl
import com.thorg.core.data.environment.directories.DirectoryThorgWorkspaceTmp

/**
 * Log directory: `$WORKSPACE/.thorg/tmp/log`
 *
 * Contains log files with date-based naming from both the server and the client.
 *
 * ## Directory Creation
 * Directory is created **lazily** when the first log entry is written.
 * This is intentional - directory creation happens via `appendText(..., createParentDirectories = true)` in [com.asgard.core.out.sink.core.file.rotating.RotatingLogFileJsonSink]
 * rather than eagerly during initialization.
 *
 * ## Server: Log Rotation
 * Log files are automatically rotated daily by
 * [com.asgard.core.out.sink.core.file.rotating.RotatingLogFilePathProviderImpl].
 * Each day gets a new log file based on UTC date. UTC is simpler to configure
 * with client libraries.
 *
 * Log files follow the pattern: {prefix}.YYYY_MM_DD.1.log where the ".1." is
 * a sequence number reserved for potential future size-based rotation within
 * a single day.
 *
 * ## Lifecycle
 * - Lives under `.thorg/tmp/` (ephemeral, not source-controlled)
 * - Automatically git-ignored via
 *   [com.thorg.core.data.environment.directories.DirectoryThorgDirInWorkspacePreparator]
 * - Can be safely deleted when server is not running
 *
 * @see com.asgard.core.out.sink.core.file.rotating.RotatingLogFileJsonSink
 * @see com.asgard.core.out.sink.core.file.rotating.RotatingLogFilePathProviderImpl
 */
@AnchorPoint("anchor_point.mmcV12TXjT6weQie9vbuTEYV.E")
class DirectoryLogs(
  parent: DirectoryThorgWorkspaceTmp,
) : DirectoryImpl(parent.resolve("logs"))
