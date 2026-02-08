package com.asgard.core.file

import java.nio.file.Path
import java.nio.file.Paths

fun FilePath.toJavaPath(): Path = Paths.get(this.absoluteNormalizedPathStr)
