package com.asgard.core.file

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType

/**
 * [File](thorg://notes/zkw7dhk38spml8nze570a0c)
 *
 * Asgard File abstraction. */
@AnchorPoint("anchor_point.p6fntJYt7pVjqlI7n9j7hc1Z")
interface File {
  /**
   * The name of the class without the full path.
   *
   * Example: Given file=/tmp/foo.txt the name is 'foo.txt.'
   * */
  val name: String

  /** Prefer to use [[path]] instead. */
  val absoluteNormalizedPathStr: String

  /** Returns instance of [[FilePath]] that allows easier manipulations
   *  of the file path. */
  val path: FilePath
  val extension: String
  val parentDirectory: Directory

  /** Creates or overwrites the file with the given text.
   *
   *  @return instance of the file. */
  fun writeText(text: String): File

  /** Creates the file with the given text or appends the text to existing file.
   *
   *  @param asNewLine when true the 'text' that is given will be prefixed with
   *  a new line. (unless the file did not yet exist/was empty)
   *  @param createParentDirectories when true will create parent directories if
   *  they do not exist.
   *  */
  fun appendText(
    text: String,
    asNewLine: Boolean = true,
    createParentDirectories: Boolean = false,
  ): File

  fun readText(): String

  fun readLines(): List<String>

  fun createParentDirectories()

  fun delete(): File

  // TODO: refactor isDirectory() to be a val
  fun isDirectory(): Boolean

  val isFile: Boolean

  /**
   * Converts this file to directory when [[isDirectory]] is true.
   *
   * This is useful when you want to perform commands that make sense
   * to perform on directory, like listing files within the directory.
   *
   * Throws when the directory does not exist, or this file is not a directory. */
  fun toDirectoryThatExists(): Directory

  fun toDirectory(mustExist: Boolean = false): Directory

  /** Verifies that the file exists. Will throw exception if the file does not exist.
   *
   *  If successful returns the same instance of file. */
  fun verifyExists(failMsgDetails: String? = null): File

  /** Verifies that the file does not exist.
   *
   * If successful returns the same instance of file handle (that does not exist).
   *
   * @param failMsgDetails optional details to add to the failure message
   * when the file exists.
   * */
  fun verifyDoesNotExist(failMsgDetails: String? = null): File

  /** Returns true if the file exists; False otherwise. */
  fun exists(): Boolean

  /**
   * Mimics unix 'touch' command.
   *
   * IF the file does not exist THEN create the file.
   * IF the file does exist THEN rev the last modified time.
   * */
  fun touch()

  /**
   * Returns last modified date of file as millis since epoch.
   *
   * If file does not exist will throw [com.asgard.core.exception.surface.AsgardFileDoesNotExistException]
   *  */
  fun lastModifiedEpochMillis(): Long

  /**
   * Format relative path as if we were placing the file from our parent directory
   * to the destination directory.
   *
   * For example a file /d1/d2/d3/f1
   *
   * With input (parentSourceDir=/d1, dest=/new-dir/) would return "/new-dir/d2/d3/f1"
   * This is useful when we are aiming to copy from one directory to another.
   * */
  fun reformatRelativeTo(
    parentSourceDir: Directory,
    dest: Directory,
  ): FilePath

  fun relativeTo(parentSourceDir: Directory): FilePath

  /** True when file starts with "." */
  val isHidden: Boolean

  /**
   * no return value: as it's not intuitive which value should be returned
   * the source file that we copied from or the destination copied file.  */
  fun copyTo(
    destPath: FilePath,
    shouldOverwrite: Boolean = false,
  ): File

  /**
   * Moves this file to the specified directory.
   *
   * @param directory The destination directory, which must exist
   * @param shouldOverwrite If true, overwrites any existing file at the destination
   *
   * @return The File instance representing the moved file at its new location
   */
  fun moveTo(
    directory: Directory,
    shouldOverwrite: Boolean = false,
  ): File

  fun moveTo(
    destination: File,
    shouldOverwrite: Boolean = false,
  ): File

  fun moveTo(
    destination: FilePath,
    shouldOverwrite: Boolean = false,
  ): File = moveTo(destination.toFile(), shouldOverwrite)

  /**
   * IF file exists THEN Clears the file, writing 0 byte content to it.
   * IF file does not exist THEN no-op.
   * */
  fun clear(): File

  fun setAsReadOnly(): File

  /**
   * Currently this is used during testing, for production code AVOID counting offsets ourselves.
   * Instead of counting offsets in our code base lean on the same parser that is providing
   * us with Location. */
  fun length(): Long

  /**
   * Reads lines from the end of the file, calling the consumer for each line.
   *
   * @param lineConsumer Function that receives each line. Returns CONTINUE to keep reading, STOP to halt.
   * @throws AsgardFileException if file cannot be read
   */
  fun readFromEnd(lineConsumer: (String) -> ShouldContinueReading)
}

fun File.toVal(): Val = Val(this, ValType.FILE)

enum class ShouldContinueReading { CONTINUE, STOP }
