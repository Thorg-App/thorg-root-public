@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.testTools

import com.asgard.AsgardEnvironment
import com.asgard.core.file.*
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.env
import com.asgard.core.util.envNullabe
import com.asgard.core.util.uuidFactory
import kotlin.time.Clock

fun tmpFileYaml(): File = tmpFile(FileExtension.YAML)

fun tmpFile(fileExtension: FileExtension = FileExtension.TXT): File = tmpFileInOutDirectory(fileExtension)

/**
 * Tmp file path in $THORG_ROOT/.out directory
 *
 * [THORG_ROOT_OUT](thorg://notes/yay4wjbnepk1m0iivi9flhs)
 *  */
fun tmpFileInOutDirectory(
  fileExtension: FileExtension = FileExtension.TXT,
  namePrefix: String = "",
): File {
  val parentDir = tmpOutDirFor("THORG_ROOT")

  return tmpFileImpl(
    parentDirOfTmpFile = parentDir.absoluteNormalizedPathStr,
    namePrefix = namePrefix,
    fileExtension = fileExtension,
  )
}

fun tmpNewDirInKotlinOutDir(dirName: String): Directory {
  val parentDir = tmpOutDirFor("THORG_KOTLIN_MP_ROOT")

  val finalSubdir =
    "${Clock.System.now().toString().replace(":", "_").replace(".", "_")}_${uuidFactory().randomUUID().take(4)}"

  return parentDir
    .toDirectory()
    .resolveDirectory(dirName)
    .resolveDirectory(
      finalSubdir,
    ).mkdirs()
}

private fun tmpOutDirFor(envVar: String): FilePath {
  var parentDir =
    filePath(
      env(envVar),
      ".out",
      "tmp",
    )

  val buildNumber = envNullabe("BUILD_NUMBER")

  if (buildNumber != null) {
    parentDir = parentDir.resolveStrictlyPrefixed(buildNumber)
  }

  return parentDir
}

private fun tmpFileImpl(
  parentDirOfTmpFile: String,
  namePrefix: String,
  fileExtension: FileExtension,
): File {
  directory(parentDirOfTmpFile).mkdirs()

  val path =
    filePath(
      parentDirOfTmpFile,
      namePrefix + uuidFactory().randomUUID(),
    ).addExtension(fileExtension)

  return path.toFile()
}

fun getTmpDirRootCanonical(): String = filePath(AsgardEnvironment.filePathRoots.tmpDirRoot).canonical

/** Creates a new test directory within temporary directory */
fun tmpTestDir(): Directory {
  val path =
    filePath(
      getTmpDirRootCanonical(),
      uuidFactory().randomUUID(),
    )

  return directory(path).mkdirs()
}

fun tmpMarkdownFile(): File = tmpFileInOutDirectory(FileExtension.MARKDOWN)

fun main(args: Array<String>) {
  println(
    tmpNewDirInKotlinOutDir("hi"),
  )
}
