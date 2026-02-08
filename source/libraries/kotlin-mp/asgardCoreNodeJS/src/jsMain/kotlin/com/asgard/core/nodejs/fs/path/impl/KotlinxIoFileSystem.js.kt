package com.asgard.core.nodejs.fs.path.impl

import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

internal actual val platformFileSystem: FileSystem = SystemFileSystem

internal actual fun getCurrentWorkingDirectory(): Path = SystemFileSystem.resolve(Path("."))
