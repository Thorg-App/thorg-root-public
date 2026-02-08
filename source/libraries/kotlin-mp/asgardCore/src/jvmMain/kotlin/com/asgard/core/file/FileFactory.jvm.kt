package com.asgard.core.file

import com.asgard.core.file.impl.FileImpl

actual fun file(path: String): File = FileImpl(path)

actual fun file(path: FilePath): File = FileImpl(path.absoluteNormalizedPathStr)
