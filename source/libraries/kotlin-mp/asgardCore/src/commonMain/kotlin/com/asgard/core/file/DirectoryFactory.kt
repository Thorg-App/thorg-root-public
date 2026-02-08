package com.asgard.core.file

import com.asgard.core.file.impl.DirectoryImpl

fun directory(path: FilePath): Directory = DirectoryImpl(path.absoluteNormalizedPathStr)

fun directory(pathStr: String): Directory = DirectoryImpl(pathStr)
