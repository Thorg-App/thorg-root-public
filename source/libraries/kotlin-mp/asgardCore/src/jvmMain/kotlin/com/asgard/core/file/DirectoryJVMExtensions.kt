package com.asgard.core.file

import java.nio.file.Path

fun Directory.toJavaPath(): Path =
  java.nio.file.Paths
    .get(this.absoluteNormalizedPathStr)

fun Directory.toJavaFile(): java.io.File = java.io.File(this.path.absoluteNormalizedPathStr)
