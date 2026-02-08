package com.asgard.core.file.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.file.*
import com.asgard.core.util.verify
import java.nio.file.Files
import java.nio.file.Paths
import java.io.File as JavaFile

private data class FileSourceDestPair(
  val source: File,
  val destination: FilePath,
)

actual open class DirectoryImpl actual constructor(
  override val rawPathStr: String,
) : AbstractDirectory(rawPathStr) {
  actual constructor(path: FilePath) : this(path.absoluteNormalizedPathStr)
  actual constructor(file: File) : this(file.path)

  actual override fun resolve(pathWithinDirectory: String): File =
    FileImpl(Paths.get(absoluteNormalizedPathStr, pathWithinDirectory).toString())

  actual override fun resolveDirectory(pathWithinDirectory: String): Directory =
    DirectoryImpl(Paths.get(absoluteNormalizedPathStr, pathWithinDirectory).toString())

  actual override fun exists(): Boolean = JavaFile(absoluteNormalizedPathStr).exists()

  actual override fun copyRecursivelyTo(destinationDir: Directory) {
    if (!exists()) {
      throw AsgardFileException(
        "Source directory does not exist",
        Val(absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "directory_path"),
      )
    }

    if (destinationDir.exists()) {
      throw AsgardFileException(
        "Destination directory already exists",
        Val(destinationDir.toFile(), ValType.FILE),
      )
    }

    JavaFile(absoluteNormalizedPathStr)
      .copyRecursively(JavaFile(destinationDir.absoluteNormalizedPathStr))
  }

  actual override fun mkdirs(): Directory {
    JavaFile(absoluteNormalizedPathStr).mkdirs()

    return this
  }

  actual override fun deleteRecursively(): Directory {
    val javaFile = JavaFile(absoluteNormalizedPathStr)

    deleteRecursively(javaFile)

    return this
  }

  actual override fun listFiles(): List<File> {
    val javaFile = JavaFile(absoluteNormalizedPathStr)

    verifyTrue(exists(), "Directory does not exist")
    verifyTrue(javaFile.isDirectory, "File is not a directory")

    return javaFile
      .listFiles()
      .map { FileImpl(it.path) }
  }

  actual override fun listFilesRecursively(shouldIncludeHidden: Boolean): List<File> {
    val javaFile = JavaFile(absoluteNormalizedPathStr)

    verifyTrue(exists(), "Directory does not exist")
    verifyTrue(javaFile.isDirectory, "File is not a directory")

    val list = mutableListOf<java.io.File>()
    collectFilesRecursively(javaFile, list, shouldIncludeHidden)
    return list.map { FileImpl(it.path) }
  }

  actual override fun copyNonHiddenContentsTo(to: Directory): Directory {
    val mapped =
      listFilesRecursively(shouldIncludeHidden = false)
        .filter { it.isFile }
        .map { FileSourceDestPair(it, it.reformatRelativeTo(this, to)) }

    mapped.forEach {
      verify(!it.destination.exists()) {
        MessageWithValues(
          "Destination file already exists",
          Val(it.destination, ValType.FILE_PATH_TYPED),
        )
      }
    }

    mapped.forEach { it.source.copyTo(it.destination) }

    return this
  }

  private fun collectFilesRecursively(
    dir: java.io.File,
    list: MutableList<java.io.File>,
    shouldIncludeHidden: Boolean,
  ) {
    dir
      .listFiles()
      ?.filterNotNull()
      ?.filter { doesPassHiddenFilter(it, shouldIncludeHidden) }
      ?.forEach {
        run {
          list.add(it)

          if (it.isDirectory && !Files.isSymbolicLink(it.toPath())) {
            collectFilesRecursively(it, list, shouldIncludeHidden)
          }
        }
      }
  }

  private fun doesPassHiddenFilter(
    it: java.io.File,
    shouldIncludeHidden: Boolean,
  ): Boolean =
    if (shouldIncludeHidden) {
      true
    } else {
      !it.isHidden
    }

  private fun verifyTrue(
    expression: Boolean,
    failMsg: String,
  ) {
    if (!expression) {
      throw asgardFileExceptionWithThisFile(failMsg)
    }
  }

  private fun asgardFileExceptionWithThisFile(msg: String) =
    AsgardFileException(
      msg,
      Val(this.toFile(), ValType.FILE),
    )

  override fun toString(): String = path.toString()

  companion object {
    fun deleteRecursively(javaFile: java.io.File) {
      javaFile.deleteRecursively()

      if (javaFile.exists()) {
        throw AsgardFileException(
          "Could not delete directory",
          Val(javaFile.path, ValType.FILE_PATH_STRING, "directory_path"),
        )
      }
    }
  }
}
