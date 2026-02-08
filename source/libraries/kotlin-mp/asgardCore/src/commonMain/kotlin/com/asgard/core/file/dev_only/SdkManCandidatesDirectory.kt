package com.asgard.core.file.dev_only

import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.DirectoryImpl

// /home/nickolaykondratyev/.sdkman/candidates/kotlin/current/bin/kotlin
class SdkManCandidatesDirectory :
  DirectoryImpl(
    Directory.home
      .resolveDirectory(".sdkman")
      .resolveDirectory("candidates")
      .path,
  ) {
  val kotlinBin: FilePath
    get(): FilePath {
      val path =
        this
          .resolveDirectory("kotlin")
          .resolveDirectory("current")
          .resolveDirectory("bin")
          .resolve("kotlin")
          .path

      require(path.exists()) {
        "Kotlin binary not found at expected location: [${path.absoluteNormalizedPathStr}]. " +
          "Is Kotlin installed via SDKMAN? On Linux/Mac run: [sdkman_wrapper install kotlin]"
      }

      return path
    }

  companion object {
    val INSTANCE = SdkManCandidatesDirectory()
  }
}
