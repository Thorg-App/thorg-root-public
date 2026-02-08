package com.thorg.devCli.internal.util.code

import com.asgard.core.util.envDirectory
import com.thorg.devCli.internal.util.code.kotlin.KotlinCodeFile

object CodeFileFinder {
  fun thorgKotlinCodeFiles(): List<KotlinCodeFile> =
    envDirectory("THORG_KOTLIN_MP_ROOT")
      .listFilesRecursively(shouldIncludeHidden = false)
      .filter { it.extension == "kt" }
      .map { KotlinCodeFile(it) }
}
