package com.asgard.core.file.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileDoesNotExistException
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.extensions.toVal
import com.asgard.core.file.*
import org.apache.commons.io.input.ReversedLinesFileReader
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributeView
import java.nio.file.attribute.FileTime
import java.io.File as JavaFile
import java.nio.file.Path as JavaPath

class FileImpl(
  override val rawPathStr: String,
) : AbstractFile(rawPathStr) {
  /**
   * This constructor is used by the JVM unit tests for JavaFile-specific
   * functionality. Avoid using this elsewhere, as it is not compatible with
   * common code.
   *
   * For source code, only instantiate FileImpl within `commonMain`.
   */
  constructor(file: JavaFile) : this(rawPathStr = file.path) {
    this.javaFile = file
  }

  private var javaFile: JavaFile = JavaFile(absoluteNormalizedPathStr)
  override val name: String get() = javaFile.name

  override val parentDirectory: Directory
    get() {
      val parentFile =
        javaFile.parentFile
          ?: throw AsgardFileException(
            "Failed to get parent directory of file",
            Val(this, ValType.FILE),
          )

      return DirectoryImpl(parentFile.toString())
    }

  override fun writeText(text: String): File {
    if (AsgardEnvironment.buildType.isNonRelease) {
      this.parentDirectory.verifyExists()
    }

    try {
      javaFile.writeText(text)
    } catch (exc: IOException) {
      throw AsgardFileException(
        "Failed to write text to file",
        Val(this, ValType.FILE),
        Val(exc),
      )
    }

    return this
  }

  override fun appendText(
    text: String,
    asNewLine: Boolean,
    createParentDirectories: Boolean,
  ): File {
    // Even if new line is requested, if the file is empty then it doesn't make
    // sense to prefix a new line to the text since it's the first line of the file.
    // Hence, we will check whether file is empty and if it is, we will not prefix
    // a new line to the text.
    if (asNewLine && fileIsNotEmpty()) {
      appendImpl("\n", createParentDirectories)
    }

    appendImpl(text, createParentDirectories)

    return this
  }

  private fun fileIsNotEmpty(): Boolean = javaFile.exists() && javaFile.length() > 0

  private fun appendImpl(
    text: String,
    createParentDirectories: Boolean,
  ) {
    createThisFileIfDoesNotExist(createParentDirectories)

    Files.write(
      Paths.get(absoluteNormalizedPathStr),
      text.toByteArray(Charsets.UTF_8),
      StandardOpenOption.APPEND,
    )
  }

  override fun lastModifiedEpochMillis(): Long =
    try {
      Files.getLastModifiedTime(Paths.get(absoluteNormalizedPathStr)).toMillis()
    } catch (e: NoSuchFileException) {
      throw AsgardFileDoesNotExistException(this, e)
    } catch (e: AccessDeniedException) {
      throw AsgardFileException(
        "Permission denied when getting last modified date.",
        this.toVal(),
        e.toVal(),
      )
    } catch (e: IOException) {
      throw AsgardFileException(
        "Failed to get last modified date.",
        this.toVal(),
        e.toVal(),
      )
    }

  override fun copyTo(
    destPath: FilePath,
    shouldOverwrite: Boolean,
  ): File {
    destPath.parent()?.let { destParent ->
      {
        directory(destParent).mkdirs()
      }
    }

    this.toJavaFile().copyTo(
      destPath.toJavaPath().toFile(),
      overwrite = shouldOverwrite,
    )

    return destPath.toFile()
  }

  override fun moveTo(
    directory: Directory,
    shouldOverwrite: Boolean,
  ): File {
    verifyExists()
    directory.verifyExists()

    val destination = directory.resolve(name)

    return moveTo(destination, shouldOverwrite)
  }

  override fun moveTo(
    destination: File,
    shouldOverwrite: Boolean,
  ): File {
    verifyExists()

    if (!shouldOverwrite) {
      destination.verifyDoesNotExist()
    }

    moveFileToDestinationOverwrite(destination)

    return destination
  }

  override fun clear(): File {
    if (exists()) {
      // Use writeText with an empty string to clear the file content
      writeText("")
    }
    return this
  }

  override fun setAsReadOnly(): File {
    if (exists()) {
      javaFile.setReadOnly()
    }

    return this
  }

  override fun length() = javaFile.length()

  private fun moveFileToDestinationOverwrite(destination: File) {
    try {
      moveFileToDestinationImpl(
        destination,
        listOf(
          StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE,
        ),
      )
    } catch (e: AtomicMoveNotSupportedException) {
      moveFileToDestinationImpl(destination, listOf(StandardCopyOption.REPLACE_EXISTING))
    }
  }

  private fun moveFileToDestinationImpl(
    destination: File,
    options: List<StandardCopyOption>,
  ) {
    // Files move is expected to throw an exception if it fails
    Files.move(
      Paths.get(absoluteNormalizedPathStr),
      Paths.get(destination.absoluteNormalizedPathStr),
      *options.toTypedArray(),
    )
  }

  override val isHidden: Boolean
    get() = javaFile.isHidden

  override fun touch() {
    createThisFileIfDoesNotExist(false)

    revLastModifiedDate()
  }

  private fun revLastModifiedDate() {
    // Just writing empty string doesn't rev the last modified time.
    // This approach does pass the unit test of revving the last
    // modified time without having to modify file.
    val view = Files.getFileAttributeView(Paths.get(absoluteNormalizedPathStr), BasicFileAttributeView::class.java)
    val currentTime = FileTime.fromMillis(System.currentTimeMillis())
    view.setTimes(currentTime, currentTime, null)
  }

  private fun createThisFileIfDoesNotExist(createParentDirectories: Boolean) {
    if (!javaFile.exists()) {
      if (!javaFile.parentFile.exists()) {
        if (createParentDirectories) {
          this.createParentDirectories()
        } else {
          throw AsgardFileException(
            "Failed to create file because parent directory does not exist.",
            Val(this, ValType.FILE),
          )
        }
      }

      val wasCreated = javaFile.createNewFile()

      verifyTrue(wasCreated, "Failed to create file.")
    }
  }

  override fun readText(): String {
    verifyExists()

    try {
      return javaFile.readText()
    } catch (exc: FileNotFoundException) {
      throw AsgardFileDoesNotExistException(this, exc)
    }
  }

  override fun readLines(): List<String> {
    verifyExists()

    return javaFile.readLines()
  }

  override fun createParentDirectories() {
    javaFile.parentFile.mkdirs()
  }

  override fun delete(): File {
    if (javaFile.exists()) {
      val wasDeleted =
        if (javaFile.isDirectory) {
          deleteDirectoryRecursively(javaFile)
        } else {
          javaFile.delete()
        }

      verifyTrue(wasDeleted, "Failed to delete file.")
    }
    return this
  }

  private fun deleteDirectoryRecursively(directory: JavaFile): Boolean {
    return try {
      // Walk the directory tree recursively and delete all the files and directories
      return Files
        .walk(Paths.get(directory.toURI()))
        .sorted(Comparator.reverseOrder())
        .map(JavaPath::toFile)
        // Call delete all and collect the status of deletion
        .map { it.delete() }
        // Make sure all the statuses of deletion are true
        .allMatch { it == true }
    } catch (e: IOException) {
      false
    }
  }

  // TODO: refactor to use 'val'
  override fun isDirectory(): Boolean = javaFile.isDirectory

  override val isFile: Boolean
    get() = javaFile.isFile

  override fun exists(): Boolean = javaFile.exists()

  /**
   * See interface documentation for usage.
   *
   * [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v):
   * [readFromEnd.optimization-candidate](thorg://notes/suqnlsc7pqmyt17uoiig2yb)
   * */
  @AnchorPoint("anchor_point.MphRkgs3qBfgJd1MyKsRGG0Z")
  override fun readFromEnd(lineConsumer: (String) -> ShouldContinueReading) {
    verifyExists()

    try {
      ReversedLinesFileReader(javaFile, Charsets.UTF_8).use { reader ->
        while (true) {
          val line = reader.readLine() ?: break // End of file reached

          if (lineConsumer(line) == ShouldContinueReading.STOP) {
            break // Consumer wants to stop
          }
        }
      }
    } catch (exc: IOException) {
      throw AsgardFileException(
        "Failed to read lines from end of file",
        Val(this, ValType.FILE),
        Val(exc),
      )
    }
  }
}
