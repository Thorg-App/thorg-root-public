package com.asgard.core.file.lock

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.NoAutomatedTests
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileLockAlreadyHeldException
import com.asgard.core.file.FilePath
import com.asgard.core.file.toVal
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.pidGetter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * A process file lock that also writes the current process PID to the lock file.
 *
 * This is useful for debugging to identify which process holds the lock.
 *
 * **WARNING:** Do not write to [lockFilePath] directly (e.g., via File.writeText()).
 * See [AsgardProcessFileLockImpl] for details on POSIX/fcntl lock behavior.
 */
@AnchorPoint("anchor_point.M7uwbYOREkemqYKDrRIbgIuI.E")
@NoAutomatedTests("[Must Test by Starting Two Instances of Server In](thorg://notes/twvgxrtfh8wglsbyhxn95n9)")
class PidWritingProcessFileLock(
  outFactory: OutFactory,
  override val lockFilePath: FilePath,
) : AsgardProcessFileLock {
  private val out = outFactory.getOutForClass(PidWritingProcessFileLock::class)

  private val pidGetter = pidGetter()
  private val fileLocker = AsgardProcessFileLockImpl(lockFilePath, outFactory)

  override suspend fun acquire() {
    fileLocker.acquire()
    // Write PID through the same channel to avoid releasing the lock.
    // See AsgardProcessFileLockImpl KDoc for why this is critical.
    fileLocker.writeContent(pidGetter.getPID().toString() + "\n")
    out.info("acquired_lock_file", lockFilePath.toVal())
  }

  /**
   * Reads content from the lock file through the same channel that holds the lock.
   *
   * On Windows, files locked with FileChannel are exclusively locked, so external reads fail.
   * This method provides a way to read the content while the lock is held.
   */
  suspend fun readContent(): String = fileLocker.readContent()

  override suspend fun release() {
    fileLocker.release()
  }

  override val isHeld: Boolean
    get() = fileLocker.isHeld
}

/**
 * JVM implementation of [AsgardProcessFileLock] using Java's FileChannel locking.
 *
 * Uses [FileChannel.tryLock] which provides OS-level exclusive file locks.
 * These locks are visible across processes (not just threads).
 *
 * **WARNING - POSIX/fcntl lock behavior:**
 * On Linux/macOS, closing ANY file descriptor to the locked file releases the lock,
 * even if the lock was acquired via a different file descriptor. This means:
 * - Do NOT use File.writeText(), FileOutputStream, or any other API that opens
 *   a separate file descriptor to the lock file while the lock is held.
 * - Use [writeContent] to write to the lock file safely through the same channel.
 *
 * @param lockFilePath The file to use for locking. Will be created if it doesn't exist.
 * @param outFactory For structured logging.
 */
class AsgardProcessFileLockImpl(
  override val lockFilePath: FilePath,
  outFactory: OutFactory,
) : AsgardProcessFileLock {
  private val out = outFactory.getOutForClass(AsgardProcessFileLockImpl::class)

  /** Mutex to protect internal state from concurrent access within this process. */
  private val mutex = Mutex()

  /** The file channel used for locking. Null when not acquired. */
  private var fileChannel: FileChannel? = null

  /** The acquired lock. Null when not held. */
  private var fileLock: FileLock? = null

  override val isHeld: Boolean
    get() = fileLock != null && fileLock?.isValid == true

  /** Note quick benchmarking showed this takes over 100ms to complete. */
  override suspend fun acquire() {
    mutex.withLock {
      if (isHeld) {
        out.debug("lock_already_held_by_this_instance") {
          listOf(Val(lockFilePath, ValType.FILE_PATH_TYPED))
        }
        return
      }

      val javaPath = Path.of(lockFilePath.absoluteNormalizedPathStr)
      ensureParentDirsExist(javaPath)

      var channel: FileChannel? = null
      try {
        // Open the channel with CREATE, READ, and WRITE options.
        // READ is needed for readContent() to work.
        channel =
          FileChannel.open(
            javaPath,
            StandardOpenOption.READ,
            StandardOpenOption.WRITE,
            StandardOpenOption.CREATE,
          )

        // Attempt non-blocking lock acquisition
        val lock = channel.tryLock() ?: throw AsgardFileLockAlreadyHeldException(lockFilePath)

        // Success - store the channel and lock
        fileChannel = channel
        fileLock = lock

        out.info(
          "file_lock_acquired",
          Val(lockFilePath, ValType.FILE_PATH_TYPED),
        )
      } catch (e: AsgardFileLockAlreadyHeldException) {
        // Clean up.
        channel?.close()
        throw e
      }
    }
  }

  /**
   * Writes content to the lock file through the same FileChannel that holds the lock.
   *
   * **IMPORTANT:** This is the ONLY safe way to write to the lock file while holding the lock.
   * Using File.writeText() or any other API that opens a separate file descriptor will
   * release the lock due to POSIX/fcntl behavior.
   *
   * @param content The string content to write to the file.
   * @throws IllegalStateException if the lock is not currently held.
   */
  suspend fun writeContent(content: String) {
    mutex.withLock {
      val channel = fileChannel ?: error("Cannot write to lock file - lock not held")
      channel.truncate(0)
      channel.position(0)
      channel.write(ByteBuffer.wrap(content.toByteArray(Charsets.UTF_8)))
      channel.force(true) // Ensure content is flushed to disk
    }
  }

  /**
   * Reads content from the lock file through the same FileChannel that holds the lock.
   *
   * **IMPORTANT:** This is the ONLY safe way to read from the lock file while holding the lock.
   * On Windows, using File.readText() or any other API that opens a separate file descriptor
   * will fail because the file is exclusively locked.
   *
   * @return The string content of the file.
   * @throws IllegalStateException if the lock is not currently held.
   */
  suspend fun readContent(): String =
    mutex.withLock {
      val channel = fileChannel ?: error("Cannot read from lock file - lock not held")
      channel.position(0)
      val size = channel.size().toInt()
      val buffer = ByteBuffer.allocate(size)
      channel.read(buffer)
      buffer.flip()
      Charsets.UTF_8.decode(buffer).toString()
    }

  private fun ensureParentDirsExist(javaPath: Path) {
    // Ensure parent directory exists (FileChannel.open with CREATE doesn't create parents)
    val parentDir = javaPath.parent

    if (parentDir != null && !Files.exists(parentDir)) {
      Files.createDirectories(parentDir)
    }
  }

  override suspend fun release() {
    mutex.withLock {
      if (!isHeld) {
        // Debug level - this is expected idempotent behavior, not a warning
        out.debug("release_called_but_lock_not_held") {
          listOf(Val(lockFilePath, ValType.FILE_PATH_TYPED))
        }
        return
      }

      fileLock?.release()
      fileLock = null

      fileChannel?.close()
      fileChannel = null

      // Single log on release (cleanup cannot fail meaningfully)
      out.info(
        "file_lock_released",
        Val(lockFilePath, ValType.FILE_PATH_TYPED),
      )
    }
  }
}
